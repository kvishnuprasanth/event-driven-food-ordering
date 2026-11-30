package com.foodordering.payment.domain;

/** Only the journal may change a payment's status; this keeps {@link Payment#moveTo} package-private. */
public final class PaymentTransitions {

    private PaymentTransitions() {}

    public static void apply(Payment payment, PaymentStatus next) {
        payment.moveTo(next);
    }
}
