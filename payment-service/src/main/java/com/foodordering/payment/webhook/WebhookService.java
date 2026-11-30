package com.foodordering.payment.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentRepository;
import com.foodordering.payment.domain.PaymentStatus;
import com.foodordering.payment.domain.TransitionSource;
import com.foodordering.payment.journal.PaymentJournal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Applies a verified gateway webhook exactly once. Recording the event id and
 * the payment transition share one transaction: either both happen or neither
 * does, and the gateway's retry delivers it again.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final WebhookEventRepository events;
    private final PaymentRepository payments;
    private final PaymentJournal journal;

    @Transactional
    public void handle(String eventId, JsonNode body) {
        if (events.existsById(eventId)) {
            log.info("Duplicate webhook {} ignored", eventId);
            return;
        }
        String type = body.path("event").asText();
        events.save(new WebhookEvent(eventId, type));

        JsonNode entity = body.path("payload").path("payment").path("entity");
        String gatewayOrderId = entity.path("order_id").asText();
        Optional<Payment> payment = payments.findByGatewayOrderId(gatewayOrderId);
        if (payment.isEmpty()) {
            log.warn("Webhook {} for unknown gateway order {}", eventId, gatewayOrderId);
            return;
        }

        switch (type) {
            case "payment.captured" -> captured(payment.get(), entity);
            // A failed attempt doesn't end the order — the customer can retry on the
            // same checkout. Recovery expires it if nothing succeeds.
            case "payment.failed" -> log.info("Payment attempt failed for {}", payment.get().getPaymentKey());
            default -> log.debug("Ignoring webhook type {}", type);
        }
    }

    private void captured(Payment payment, JsonNode entity) {
        long amount = entity.path("amount").asLong();
        if (amount != payment.getAmountPaise()) {
            // Never mark success on a mismatched amount; needs a human
            log.error("Amount mismatch for {}: expected {} got {}", payment.getPaymentKey(), payment.getAmountPaise(), amount);
            return;
        }
        String gatewayPaymentId = entity.path("id").asText();
        journal.transition(payment.getPaymentKey(), PaymentStatus.SUCCESS, TransitionSource.WEBHOOK,
                "captured " + gatewayPaymentId, p -> p.setGatewayPaymentId(gatewayPaymentId));
    }
}
