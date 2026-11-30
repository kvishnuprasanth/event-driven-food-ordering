package com.foodordering.payment.domain;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);

    boolean existsByOrderIdAndStatus(String orderId, PaymentStatus status);

    List<Payment> findByStatusInAndUpdatedAtBeforeOrderByUpdatedAt(
            Collection<PaymentStatus> statuses, Instant before, Limit limit);
}
