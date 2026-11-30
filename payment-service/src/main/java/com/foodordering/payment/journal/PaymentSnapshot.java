package com.foodordering.payment.journal;

import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentStatus;
import com.foodordering.payment.domain.TransitionSource;

import java.time.Instant;

/**
 * Full state of a payment after one transition. The same record is written to
 * Kafka (payment-keys, payment-events) and Redis, so any one copy is enough to
 * rebuild the others.
 */
public record PaymentSnapshot(
        String eventId,
        String paymentKey,
        String orderId,
        String customerId,
        long amountPaise,
        String currency,
        PaymentStatus status,
        PaymentStatus previousStatus,
        String gatewayOrderId,
        String gatewayPaymentId,
        TransitionSource source,
        Instant occurredAt
) {
    public static PaymentSnapshot of(Payment p, PaymentStatus previous, TransitionSource source) {
        return new PaymentSnapshot(
                p.getPaymentKey() + ":" + p.getVersion() + ":" + p.getStatus(),
                p.getPaymentKey(), p.getOrderId(), p.getCustomerId(), p.getAmountPaise(),
                p.getCurrency(), p.getStatus(), previous, p.getGatewayOrderId(),
                p.getGatewayPaymentId(), source, Instant.now());
    }
}
