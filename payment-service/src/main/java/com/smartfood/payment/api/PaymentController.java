package com.smartfood.payment.api;

import com.smartfood.payment.api.PaymentDtos.CreateIntentRequest;
import com.smartfood.payment.api.PaymentDtos.PaymentIntentResponse;
import com.smartfood.payment.api.PaymentDtos.PaymentStatusResponse;
import com.smartfood.payment.security.AuthUser;
import com.smartfood.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService service;

    @PostMapping("/intent")
    public PaymentIntentResponse createIntent(
            @AuthenticationPrincipal AuthUser user,
            @RequestHeader("Idempotency-Key") @Pattern(regexp = "[A-Za-z0-9-]{8,128}") String idempotencyKey,
            @Valid @RequestBody CreateIntentRequest request) {
        return PaymentIntentResponse.of(
                service.createIntent(user.id(), idempotencyKey, request.orderId(), request.amountPaise()));
    }

    @GetMapping("/{paymentKey}")
    public PaymentStatusResponse status(@AuthenticationPrincipal AuthUser user, @PathVariable String paymentKey) {
        return PaymentStatusResponse.of(service.get(paymentKey, user.id()));
    }
}
