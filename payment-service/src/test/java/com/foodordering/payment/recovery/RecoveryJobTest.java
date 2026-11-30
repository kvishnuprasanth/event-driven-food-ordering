package com.foodordering.payment.recovery;

import com.foodordering.payment.TestData;
import com.foodordering.payment.cache.PaymentKeyCache;
import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentRepository;
import com.foodordering.payment.domain.PaymentStatus;
import com.foodordering.payment.domain.TransitionSource;
import com.foodordering.payment.gateway.PaymentGateway;
import com.foodordering.payment.gateway.PaymentGateway.GatewayStatus;
import com.foodordering.payment.journal.PaymentJournal;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RecoveryJobTest {

    private final PaymentJournal journal = mock(PaymentJournal.class);
    private final PaymentGateway gateway = mock(PaymentGateway.class);
    private final RecoveryJob job = new RecoveryJob(mock(PaymentRepository.class), journal, gateway,
            mock(PaymentKeyCache.class), TestData.props());

    @Test
    void missedWebhookIsRecoveredFromGateway() {
        Payment p = aged(TestData.payment("k1", PaymentStatus.GATEWAY_CREATED), Duration.ofMinutes(5));
        when(gateway.fetchStatus(p.getGatewayOrderId())).thenReturn(new GatewayStatus(GatewayStatus.State.PAID, "pay_1"));

        job.settle(p);

        verify(journal).transition(eq("k1"), eq(PaymentStatus.SUCCESS), eq(TransitionSource.RECOVERY), anyString(), any());
    }

    @Test
    void unpaidGatewayOrderExpiresAfterTimeout() {
        Payment p = aged(TestData.payment("k1", PaymentStatus.GATEWAY_CREATED), Duration.ofMinutes(45));
        when(gateway.fetchStatus(anyString())).thenReturn(new GatewayStatus(GatewayStatus.State.PENDING, null));

        job.settle(p);

        verify(journal).transition(eq("k1"), eq(PaymentStatus.EXPIRED), eq(TransitionSource.RECOVERY), anyString(), any());
    }

    @Test
    void recentUnpaidOrderIsLeftAlone() {
        Payment p = aged(TestData.payment("k1", PaymentStatus.GATEWAY_CREATED), Duration.ofMinutes(5));
        when(gateway.fetchStatus(anyString())).thenReturn(new GatewayStatus(GatewayStatus.State.PENDING, null));

        job.settle(p);

        verifyNoInteractions(journal);
    }

    @Test
    void initiatedPaymentThatNeverReachedGatewayFails() {
        Payment p = aged(TestData.payment("k1", PaymentStatus.INITIATED), Duration.ofMinutes(20));

        job.settle(p);

        verify(journal).transition(eq("k1"), eq(PaymentStatus.FAILED), eq(TransitionSource.RECOVERY), anyString(), any());
        verifyNoInteractions(gateway);
    }

    private static Payment aged(Payment p, Duration age) {
        ReflectionTestUtils.setField(p, "createdAt", Instant.now().minus(age));
        return p;
    }
}
