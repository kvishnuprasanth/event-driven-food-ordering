package com.foodordering.payment.service;

import com.foodordering.payment.TestData;
import com.foodordering.payment.api.ApiException;
import com.foodordering.payment.cache.PaymentKeyCache;
import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentRepository;
import com.foodordering.payment.domain.PaymentStatus;
import com.foodordering.payment.gateway.PaymentGateway;
import com.foodordering.payment.journal.PaymentJournal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PaymentJournal journal = mock(PaymentJournal.class);
    private final PaymentKeyCache cache = mock(PaymentKeyCache.class);
    private final PaymentGateway gateway = mock(PaymentGateway.class);
    private PaymentService service;

    @BeforeEach
    void setUp() {
        var props = TestData.props();
        service = new PaymentService(payments, journal, cache, gateway, new OrderAmountPolicy(props), props);
        when(cache.claimIdempotencyKey(anyString(), anyString())).thenReturn(Optional.empty());
        when(cache.tryLock(anyString(), any())).thenReturn(Optional.of("token"));
        when(journal.create(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void sameIdempotencyKeyReturnsSamePaymentWithoutChargingAgain() {
        Payment existing = TestData.payment("k1", PaymentStatus.GATEWAY_CREATED);
        when(payments.findByIdempotencyKey("idem-k1")).thenReturn(Optional.of(existing));

        Payment result = service.createIntent("cust-1", "idem-k1", "order-1", 33_000);

        assertThat(result).isSameAs(existing);
        verifyNoInteractions(gateway);
        verify(journal, never()).create(any());
    }

    @Test
    void keyIsRecordedBeforeTheGatewayIsCalled() {
        when(gateway.createOrder(anyString(), anyLong(), anyString()))
                .thenReturn(new PaymentGateway.GatewayOrder("order_gw", 33_000, "INR"));

        service.createIntent("cust-1", "idem-new", "order-1", 33_000);

        var order = inOrder(journal, gateway);
        order.verify(journal).create(any());
        order.verify(gateway).createOrder(anyString(), eq(33_000L), eq("INR"));
        order.verify(journal).transition(anyString(), eq(PaymentStatus.GATEWAY_CREATED), any(), anyString(), any());
        verify(cache).release(eq("order:order-1"), eq("token"));
    }

    @Test
    void gatewayOutageLeavesPaymentInitiatedAndAsksForRetry() {
        when(gateway.createOrder(anyString(), anyLong(), anyString()))
                .thenThrow(new ResourceAccessException("timeout"));

        assertThatThrownBy(() -> service.createIntent("cust-1", "idem-new", "order-1", 33_000))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        verify(journal).create(any());
        verify(journal, never()).transition(anyString(), any(), any(), anyString(), any());
        verify(cache).release(eq("order:order-1"), eq("token"));
    }

    @Test
    void alreadyPaidOrderIsRejected() {
        when(payments.existsByOrderIdAndStatus("order-1", PaymentStatus.SUCCESS)).thenReturn(true);

        assertThatThrownBy(() -> service.createIntent("cust-1", "idem-new", "order-1", 33_000))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("already paid");
        verifyNoInteractions(gateway);
    }

    @Test
    void idempotencyKeyFromAnotherCustomerIsRejected() {
        Payment existing = TestData.payment("k1", PaymentStatus.GATEWAY_CREATED);
        when(payments.findByIdempotencyKey("idem-k1")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.createIntent("someone-else", "idem-k1", "order-1", 33_000))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void secondAttemptWhileOrderIsLockedIsRejected() {
        when(cache.tryLock(eq("order:order-1"), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createIntent("cust-1", "idem-new", "order-1", 33_000))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("in progress");
        verify(journal, never()).create(any());
    }
}
