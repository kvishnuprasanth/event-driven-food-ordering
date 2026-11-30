package com.foodordering.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "payments")
@Getter
@Setter(AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

    /** Our payment key: generated before any external call, sent to the gateway as the receipt. */
    @Id
    @Column(name = "payment_key")
    private String paymentKey;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    @Column(name = "order_id", nullable = false)
    private String orderId;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;

    @Column(nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Setter
    @Column(name = "gateway_order_id")
    private String gatewayOrderId;

    @Setter
    @Column(name = "gateway_payment_id")
    private String gatewayPaymentId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Optimistic lock: two writers racing on the same payment can't both win. */
    @Version
    private long version;

    public static Payment initiate(String paymentKey, String idempotencyKey, String orderId,
                                   String customerId, long amountPaise, String currency) {
        Payment p = new Payment();
        p.paymentKey = paymentKey;
        p.idempotencyKey = idempotencyKey;
        p.orderId = orderId;
        p.customerId = customerId;
        p.amountPaise = amountPaise;
        p.currency = currency;
        p.status = PaymentStatus.INITIATED;
        p.createdAt = p.updatedAt = Instant.now();
        return p;
    }

    void moveTo(PaymentStatus next) {
        if (!status.canMoveTo(next)) {
            throw new IllegalStateException("Illegal payment transition " + status + " -> " + next);
        }
        status = next;
        updatedAt = Instant.now();
    }
}
