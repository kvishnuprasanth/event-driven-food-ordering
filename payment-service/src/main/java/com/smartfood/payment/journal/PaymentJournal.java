package com.smartfood.payment.journal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartfood.payment.cache.PaymentKeyCache;
import com.smartfood.payment.config.PaymentProperties;
import com.smartfood.payment.domain.LedgerEntry;
import com.smartfood.payment.domain.LedgerRepository;
import com.smartfood.payment.domain.Payment;
import com.smartfood.payment.domain.PaymentRepository;
import com.smartfood.payment.domain.PaymentStatus;
import com.smartfood.payment.domain.PaymentTransitions;
import com.smartfood.payment.domain.TransitionSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.function.Consumer;

/**
 * The only way a payment is created or changes state.
 *
 * <p>Inside one database transaction it writes the payment row, a ledger entry and
 * outbox rows for Kafka. After the commit it pushes the new state to Redis and
 * asks the relay to publish immediately. If Redis or Kafka are down at that
 * moment nothing is lost: the outbox rows stay unpublished and the relay retries.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentJournal {

    private final PaymentRepository payments;
    private final LedgerRepository ledger;
    private final OutboxRepository outbox;
    private final OutboxRelay relay;
    private final PaymentKeyCache cache;
    private final PaymentProperties props;
    private final ObjectMapper mapper;

    @Transactional
    public Payment create(Payment payment) {
        Payment saved = payments.saveAndFlush(payment);
        record(saved, null, TransitionSource.API, "created");
        return saved;
    }

    /**
     * Moves a payment to {@code next}. Re-applying the current status is a no-op,
     * which makes duplicate webhooks and repeated recovery runs harmless.
     */
    @Transactional
    public Payment transition(String paymentKey, PaymentStatus next, TransitionSource source,
                              String detail, Consumer<Payment> mutate) {
        Payment payment = payments.findById(paymentKey)
                .orElseThrow(() -> new IllegalArgumentException("Unknown payment " + paymentKey));
        if (payment.getStatus() == next) {
            return payment;
        }
        PaymentStatus previous = payment.getStatus();
        mutate.accept(payment);
        PaymentTransitions.apply(payment, next);
        Payment saved = payments.saveAndFlush(payment);
        record(saved, previous, source, detail);
        return saved;
    }

    private void record(Payment payment, PaymentStatus previous, TransitionSource source, String detail) {
        ledger.save(new LedgerEntry(payment.getPaymentKey(), previous, payment.getStatus(), source, detail));

        PaymentSnapshot snapshot = PaymentSnapshot.of(payment, previous, source);
        String json = toJson(snapshot);
        List<OutboxEvent> rows = outbox.saveAll(List.of(
                new OutboxEvent(props.topics().paymentKeys(), payment.getPaymentKey(), json),
                new OutboxEvent(props.topics().paymentEvents(), payment.getOrderId(), json)));

        List<Long> ids = rows.stream().map(OutboxEvent::getId).toList();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                cache.put(snapshot);      // best effort; Postgres already has the truth
                relay.publishNow(ids);    // best effort; the scheduled relay is the guarantee
            }
        });
        log.info("payment {} {} -> {} via {}", payment.getPaymentKey(), previous, payment.getStatus(), source);
    }

    private String toJson(PaymentSnapshot snapshot) {
        try {
            return mapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialise payment snapshot", e);
        }
    }
}
