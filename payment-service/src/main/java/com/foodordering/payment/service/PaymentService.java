package com.foodordering.payment.service;

import com.foodordering.payment.api.ApiException;
import com.foodordering.payment.cache.PaymentKeyCache;
import com.foodordering.payment.config.PaymentProperties;
import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentRepository;
import com.foodordering.payment.domain.PaymentStatus;
import com.foodordering.payment.domain.TransitionSource;
import com.foodordering.payment.gateway.PaymentGateway;
import com.foodordering.payment.journal.PaymentJournal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.Optional;
import java.util.UUID;

/**
 * Creates payment intents. The order of operations is what makes it lossless:
 * the payment key is durably recorded (Postgres → outbox → Kafka, plus Redis)
 * <em>before</em> the gateway is called, and the gateway receives the same key
 * as its receipt. Whatever crashes afterwards, some copy of the key survives.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository payments;
    private final PaymentJournal journal;
    private final PaymentKeyCache cache;
    private final PaymentGateway gateway;
    private final OrderAmountPolicy amountPolicy;
    private final PaymentProperties props;

    public Payment createIntent(String customerId, String idempotencyKey, String orderId, long amountPaise) {
        // 1. Replay: the same Idempotency-Key always returns the same payment
        Optional<Payment> existing = payments.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return resume(owned(existing.get(), customerId));
        }

        amountPolicy.check(orderId, customerId, amountPaise);
        if (payments.existsByOrderIdAndStatus(orderId, PaymentStatus.SUCCESS)) {
            throw new ApiException(HttpStatus.CONFLICT, "Order is already paid");
        }

        // 2. Fast duplicate check in Redis (two clicks racing each other)
        String paymentKey = UUID.randomUUID().toString();
        Optional<String> claimedBy = cache.claimIdempotencyKey(idempotencyKey, paymentKey);
        if (claimedBy.isPresent()) {
            return payments.findById(claimedBy.get())
                    .map(p -> resume(owned(p, customerId)))
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                            "A request with this Idempotency-Key is in progress, retry shortly"));
        }

        // 3. One payment attempt per order at a time
        String lockName = "order:" + orderId;
        String token = cache.tryLock(lockName, props.orderLockTtl())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                        "Another payment for this order is in progress"));
        try {
            // 4. Record the key durably before touching the gateway
            Payment payment;
            try {
                payment = journal.create(Payment.initiate(
                        paymentKey, idempotencyKey, orderId, customerId, amountPaise, props.currency()));
            } catch (DataIntegrityViolationException e) {
                // Redis was down and a concurrent request won the Postgres unique constraint
                return payments.findByIdempotencyKey(idempotencyKey)
                        .map(p -> resume(owned(p, customerId)))
                        .orElseThrow(() -> e);
            }
            return resume(payment);
        } finally {
            cache.release(lockName, token);
        }
    }

    public Payment get(String paymentKey, String customerId) {
        return payments.findById(paymentKey)
                .filter(p -> p.getCustomerId().equals(customerId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    /** 5. Create the gateway order. Safe to repeat: a retry continues where the last attempt stopped. */
    private Payment resume(Payment payment) {
        if (payment.getStatus() != PaymentStatus.INITIATED) {
            return payment;
        }
        PaymentGateway.GatewayOrder order;
        try {
            order = gateway.createOrder(payment.getPaymentKey(), payment.getAmountPaise(), payment.getCurrency());
        } catch (RestClientException e) {
            log.warn("Gateway order creation failed for {}: {}", payment.getPaymentKey(), e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment provider unavailable, retry with the same Idempotency-Key");
        }
        return journal.transition(payment.getPaymentKey(), PaymentStatus.GATEWAY_CREATED, TransitionSource.API,
                "gateway order " + order.id(), p -> p.setGatewayOrderId(order.id()));
    }

    private static Payment owned(Payment payment, String customerId) {
        if (!payment.getCustomerId().equals(customerId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Idempotency-Key already used");
        }
        return payment;
    }
}
