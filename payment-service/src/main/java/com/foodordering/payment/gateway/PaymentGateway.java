package com.foodordering.payment.gateway;

/** The external payment provider. Implementations must be safe to call again after a timeout. */
public interface PaymentGateway {

    /** Creates a gateway order; {@code receipt} is our payment key so the gateway holds a copy of it. */
    GatewayOrder createOrder(String receipt, long amountPaise, String currency);

    /** Asks the gateway what actually happened — used by recovery when we missed a webhook. */
    GatewayStatus fetchStatus(String gatewayOrderId);

    boolean verifyWebhook(String rawBody, String signature);

    record GatewayOrder(String id, long amountPaise, String currency) {}

    record GatewayStatus(State state, String paymentId) {
        public enum State { PAID, FAILED, PENDING }
    }
}
