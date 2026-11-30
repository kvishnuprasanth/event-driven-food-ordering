package com.foodordering.payment.service;

import com.foodordering.payment.api.ApiException;
import com.foodordering.payment.config.PaymentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Decides whether an amount may be charged for an order.
 *
 * <p>Today it only enforces bounds. Before going live this must ask the order
 * service for the order's real total and owner; trusting the client's amount
 * would let a customer pay ₹1 for a ₹500 order. See README → Known gaps.
 */
@Component
@RequiredArgsConstructor
public class OrderAmountPolicy {

    private final PaymentProperties props;

    public void check(String orderId, String customerId, long amountPaise) {
        if (amountPaise <= 0 || amountPaise > props.maxAmountPaise()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Amount must be between 1 paisa and " + props.maxAmountPaise() + " paise");
        }
    }
}
