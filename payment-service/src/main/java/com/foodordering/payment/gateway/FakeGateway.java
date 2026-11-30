package com.foodordering.payment.gateway;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory gateway for local development and tests. Webhooks are signed with
 * the fixed secret {@value #WEBHOOK_SECRET}; call {@link #markPaid} to simulate
 * a customer paying.
 */
@Component
@ConditionalOnProperty(name = "payment.gateway", havingValue = "fake", matchIfMissing = true)
public class FakeGateway implements PaymentGateway {

    public static final String WEBHOOK_SECRET = "fake-webhook-secret";

    private final Map<String, GatewayStatus> orders = new ConcurrentHashMap<>();

    @Override
    public GatewayOrder createOrder(String receipt, long amountPaise, String currency) {
        String id = "order_fake_" + UUID.randomUUID().toString().substring(0, 12);
        orders.put(id, new GatewayStatus(GatewayStatus.State.PENDING, null));
        return new GatewayOrder(id, amountPaise, currency);
    }

    @Override
    public GatewayStatus fetchStatus(String gatewayOrderId) {
        return orders.getOrDefault(gatewayOrderId, new GatewayStatus(GatewayStatus.State.PENDING, null));
    }

    @Override
    public boolean verifyWebhook(String rawBody, String signature) {
        return HmacSignatures.matches(WEBHOOK_SECRET, rawBody, signature);
    }

    public void markPaid(String gatewayOrderId) {
        orders.put(gatewayOrderId, new GatewayStatus(GatewayStatus.State.PAID, "pay_fake_" + gatewayOrderId));
    }
}
