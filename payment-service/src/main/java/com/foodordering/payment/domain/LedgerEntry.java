package com.foodordering.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Append-only audit trail: one row per state change, never updated or deleted. */
@Entity
@Table(name = "payment_ledger")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_key", nullable = false)
    private String paymentKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status")
    private PaymentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false)
    private PaymentStatus toStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransitionSource source;

    private String detail;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public LedgerEntry(String paymentKey, PaymentStatus from, PaymentStatus to,
                       TransitionSource source, String detail) {
        this.paymentKey = paymentKey;
        this.fromStatus = from;
        this.toStatus = to;
        this.source = source;
        this.detail = detail;
        this.createdAt = Instant.now();
    }
}
