package com.foodordering.payment.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodordering.payment.gateway.PaymentGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gateway → us. The raw body is verified against the HMAC signature before it
 * is parsed; anything unsigned is rejected. A 2xx tells the gateway to stop
 * retrying, so we only return one after the event is safely committed.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class WebhookController {

    private final PaymentGateway gateway;
    private final WebhookService service;
    private final ObjectMapper mapper;

    @PostMapping("/webhooks/razorpay")
    public ResponseEntity<Void> razorpay(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) throws Exception {
        if (!gateway.verifyWebhook(rawBody, signature)) {
            log.warn("Rejected webhook with invalid signature");
            return ResponseEntity.status(401).build();
        }
        if (eventId == null || eventId.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        JsonNode body = mapper.readTree(rawBody);
        service.handle(eventId, body);
        return ResponseEntity.ok().build();
    }
}
