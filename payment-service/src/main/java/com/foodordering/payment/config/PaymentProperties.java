package com.foodordering.payment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "payment")
public record PaymentProperties(
        String gateway,
        String currency,
        long maxAmountPaise,
        Duration idempotencyTtl,
        Duration orderLockTtl,
        Topics topics,
        Outbox outbox,
        Recovery recovery,
        Razorpay razorpay
) {
    public record Topics(String paymentKeys, String paymentEvents, int replicationFactor) {}

    public record Outbox(Duration pollInterval, int batchSize) {}

    public record Recovery(Duration interval, Duration initialDelay, Duration staleAfter,
                           Duration initiatedTimeout, Duration gatewayOrderTimeout) {}

    public record Razorpay(String baseUrl, String keyId, String keySecret, String webhookSecret) {}
}
