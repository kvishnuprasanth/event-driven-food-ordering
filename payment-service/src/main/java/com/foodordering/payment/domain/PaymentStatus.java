package com.foodordering.payment.domain;

import java.util.Map;
import java.util.Set;

/**
 * Payment state machine. Every change goes through {@link #canMoveTo} so an
 * out-of-order webhook or a racing recovery run can never move a payment backwards.
 *
 * <pre>
 * INITIATED ──► GATEWAY_CREATED ──► SUCCESS ──► REFUNDED
 *     │                 │
 *     └──► FAILED ◄─────┤
 *                       └──► EXPIRED
 * </pre>
 */
public enum PaymentStatus {
    INITIATED,
    GATEWAY_CREATED,
    SUCCESS,
    FAILED,
    EXPIRED,
    REFUNDED;

    private static final Map<PaymentStatus, Set<PaymentStatus>> ALLOWED = Map.of(
            INITIATED, Set.of(GATEWAY_CREATED, FAILED),
            GATEWAY_CREATED, Set.of(SUCCESS, FAILED, EXPIRED),
            SUCCESS, Set.of(REFUNDED),
            FAILED, Set.of(),
            EXPIRED, Set.of(),
            REFUNDED, Set.of()
    );

    public boolean canMoveTo(PaymentStatus next) {
        return ALLOWED.get(this).contains(next);
    }

    /** Money may still move: these are the payments recovery has to resolve. */
    public boolean isInFlight() {
        return this == INITIATED || this == GATEWAY_CREATED;
    }
}
