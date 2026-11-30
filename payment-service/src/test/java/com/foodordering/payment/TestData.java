package com.foodordering.payment;

import com.foodordering.payment.config.PaymentProperties;
import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentStatus;
import com.foodordering.payment.domain.PaymentTransitions;

import java.time.Duration;

public final class TestData {

    private TestData() {}

    public static PaymentProperties props() {
        return new PaymentProperties("fake", "INR", 5_000_000, Duration.ofHours(24), Duration.ofSeconds(30),
                new PaymentProperties.Topics("payment-keys", "payment-events", 1),
                new PaymentProperties.Outbox(Duration.ofSeconds(2), 100),
                new PaymentProperties.Recovery(Duration.ofMinutes(5), Duration.ofSeconds(30), Duration.ofMinutes(2),
                        Duration.ofMinutes(15), Duration.ofMinutes(30)),
                new PaymentProperties.Razorpay("https://api.razorpay.com/v1", "", "", ""));
    }

    public static Payment payment(String key, PaymentStatus status) {
        Payment p = Payment.initiate(key, "idem-" + key, "order-1", "cust-1", 33_000, "INR");
        if (status != PaymentStatus.INITIATED) {
            PaymentTransitions.apply(p, PaymentStatus.GATEWAY_CREATED);
            p.setGatewayOrderId("order_gw_" + key);
            if (status != PaymentStatus.GATEWAY_CREATED) {
                PaymentTransitions.apply(p, status);
            }
        }
        return p;
    }
}
