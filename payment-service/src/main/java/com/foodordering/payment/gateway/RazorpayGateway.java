package com.foodordering.payment.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.foodordering.payment.config.PaymentProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Razorpay Orders API over plain HTTP — no SDK, so every call is visible here. */
@Component
@ConditionalOnProperty(name = "payment.gateway", havingValue = "razorpay")
public class RazorpayGateway implements PaymentGateway {

    private final RestClient http;
    private final String webhookSecret;

    public RazorpayGateway(PaymentProperties props, RestClient.Builder builder) {
        PaymentProperties.Razorpay rp = props.razorpay();
        if (rp.keyId().isBlank() || rp.keySecret().isBlank() || rp.webhookSecret().isBlank()) {
            throw new IllegalStateException("RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET and RAZORPAY_WEBHOOK_SECRET are required");
        }
        this.http = builder
                .baseUrl(rp.baseUrl())
                .defaultHeaders(h -> h.setBasicAuth(rp.keyId(), rp.keySecret()))
                .build();
        this.webhookSecret = rp.webhookSecret();
    }

    @Override
    public GatewayOrder createOrder(String receipt, long amountPaise, String currency) {
        JsonNode body = http.post().uri("/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "amount", amountPaise,
                        "currency", currency,
                        "receipt", receipt,
                        "notes", Map.of("paymentKey", receipt)))
                .retrieve()
                .body(JsonNode.class);
        return new GatewayOrder(body.path("id").asText(), body.path("amount").asLong(), body.path("currency").asText());
    }

    @Override
    public GatewayStatus fetchStatus(String gatewayOrderId) {
        JsonNode body = http.get().uri("/orders/{id}/payments", gatewayOrderId)
                .retrieve()
                .body(JsonNode.class);
        GatewayStatus result = new GatewayStatus(GatewayStatus.State.PENDING, null);
        for (JsonNode payment : body.path("items")) {
            String status = payment.path("status").asText();
            if ("captured".equals(status)) {
                return new GatewayStatus(GatewayStatus.State.PAID, payment.path("id").asText());
            }
            if ("failed".equals(status)) {
                // A failed attempt doesn't end the order: the customer may retry and succeed
                result = new GatewayStatus(GatewayStatus.State.FAILED, payment.path("id").asText());
            }
        }
        return result;
    }

    @Override
    public boolean verifyWebhook(String rawBody, String signature) {
        return HmacSignatures.matches(webhookSecret, rawBody, signature);
    }
}
