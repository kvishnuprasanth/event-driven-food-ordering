package com.foodordering.payment.recovery;

import com.foodordering.payment.cache.PaymentKeyCache;
import com.foodordering.payment.config.PaymentProperties;
import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentRepository;
import com.foodordering.payment.domain.PaymentStatus;
import com.foodordering.payment.domain.TransitionSource;
import com.foodordering.payment.gateway.PaymentGateway;
import com.foodordering.payment.gateway.PaymentGateway.GatewayStatus;
import com.foodordering.payment.journal.PaymentJournal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Settles every payment we lost track of: crashes mid-flow, missed webhooks,
 * customers who closed the checkout. Reads Postgres (the source of truth) and
 * asks the gateway what really happened.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecoveryJob {

    private static final int BATCH = 100;
    private static final String LOCK = "recovery";

    private final PaymentRepository payments;
    private final PaymentJournal journal;
    private final PaymentGateway gateway;
    private final PaymentKeyCache cache;
    private final PaymentProperties props;

    @Scheduled(fixedDelayString = "${payment.recovery.interval}",
               initialDelayString = "${payment.recovery.initial-delay}")
    public void run() {
        // Only one instance sweeps at a time; the others skip this round
        String token = cache.tryLock(LOCK, props.recovery().interval()).orElse(null);
        if (token == null) {
            return;
        }
        try {
            Instant staleBefore = Instant.now().minus(props.recovery().staleAfter());
            List<Payment> stuck = payments.findByStatusInAndUpdatedAtBeforeOrderByUpdatedAt(
                    List.of(PaymentStatus.INITIATED, PaymentStatus.GATEWAY_CREATED), staleBefore, Limit.of(BATCH));
            stuck.forEach(this::settle);
            if (!stuck.isEmpty()) {
                log.info("Recovery checked {} stuck payments", stuck.size());
            }
        } finally {
            cache.release(LOCK, token);
        }
    }

    void settle(Payment payment) {
        try {
            Duration age = Duration.between(payment.getCreatedAt(), Instant.now());
            switch (payment.getStatus()) {
                case INITIATED -> {
                    // The client never received a gateway order id, so the customer can't have paid
                    if (age.compareTo(props.recovery().initiatedTimeout()) > 0) {
                        journal.transition(payment.getPaymentKey(), PaymentStatus.FAILED,
                                TransitionSource.RECOVERY, "never reached gateway", p -> {});
                    }
                }
                case GATEWAY_CREATED -> settleWithGateway(payment, age);
                default -> { }
            }
        } catch (OptimisticLockingFailureException e) {
            log.info("Payment {} changed concurrently (likely a webhook), skipping", payment.getPaymentKey());
        } catch (DataIntegrityViolationException e) {
            // Two different payments for the same order both succeeded at the gateway
            log.error("DOUBLE PAYMENT for order {} (payment {}) — refund required",
                    payment.getOrderId(), payment.getPaymentKey());
        } catch (RuntimeException e) {
            log.warn("Recovery of {} failed, will retry next round: {}", payment.getPaymentKey(), e.getMessage());
        }
    }

    private void settleWithGateway(Payment payment, Duration age) {
        GatewayStatus status = gateway.fetchStatus(payment.getGatewayOrderId());
        if (status.state() == GatewayStatus.State.PAID) {
            journal.transition(payment.getPaymentKey(), PaymentStatus.SUCCESS, TransitionSource.RECOVERY,
                    "found captured " + status.paymentId(), p -> p.setGatewayPaymentId(status.paymentId()));
        } else if (age.compareTo(props.recovery().gatewayOrderTimeout()) > 0) {
            journal.transition(payment.getPaymentKey(), PaymentStatus.EXPIRED, TransitionSource.RECOVERY,
                    "unpaid after " + age.toMinutes() + " min", p -> {});
        }
    }
}
