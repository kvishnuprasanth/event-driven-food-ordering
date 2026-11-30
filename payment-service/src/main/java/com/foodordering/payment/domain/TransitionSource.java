package com.foodordering.payment.domain;

/** Who caused a state change — recorded in the ledger for audits and debugging. */
public enum TransitionSource {
    API,
    WEBHOOK,
    RECOVERY
}
