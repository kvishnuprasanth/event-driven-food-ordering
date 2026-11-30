package com.foodordering.payment.api;

import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class PaymentDtos {

    private PaymentDtos() {}

    /** {@code amount} is in rupees (what the customer sees), e.g. 329.50. */
    public record CreateIntentRequest(
            @NotBlank String orderId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 7, fraction = 2) BigDecimal amount
    ) {
        public long amountPaise() {
            return amount.movePointRight(2).longValueExact();
        }
    }

    /** {@code amount} is in paise, ready to hand to the gateway's checkout. */
    public record PaymentIntentResponse(String paymentKey, String gatewayOrderId, long amount,
                                        String currency, PaymentStatus status) {
        public static PaymentIntentResponse of(Payment p) {
            return new PaymentIntentResponse(p.getPaymentKey(), p.getGatewayOrderId(),
                    p.getAmountPaise(), p.getCurrency(), p.getStatus());
        }
    }

    public record PaymentStatusResponse(String paymentKey, String orderId, PaymentStatus status) {
        public static PaymentStatusResponse of(Payment p) {
            return new PaymentStatusResponse(p.getPaymentKey(), p.getOrderId(), p.getStatus());
        }
    }
}
