package com.foodordering.payment.domain;

import org.junit.jupiter.api.Test;

import static com.foodordering.payment.domain.PaymentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentStatusTest {

    @Test
    void happyPathIsAllowed() {
        assertThat(INITIATED.canMoveTo(GATEWAY_CREATED)).isTrue();
        assertThat(GATEWAY_CREATED.canMoveTo(SUCCESS)).isTrue();
        assertThat(SUCCESS.canMoveTo(REFUNDED)).isTrue();
    }

    @Test
    void settledPaymentsNeverMoveBackwards() {
        assertThat(SUCCESS.canMoveTo(FAILED)).isFalse();
        assertThat(SUCCESS.canMoveTo(GATEWAY_CREATED)).isFalse();
        assertThat(FAILED.canMoveTo(SUCCESS)).isFalse();
        assertThat(EXPIRED.canMoveTo(SUCCESS)).isFalse();
    }

    @Test
    void cannotSkipTheGateway() {
        assertThat(INITIATED.canMoveTo(SUCCESS)).isFalse();
    }

    @Test
    void onlyOpenPaymentsAreInFlight() {
        assertThat(INITIATED.isInFlight()).isTrue();
        assertThat(GATEWAY_CREATED.isInFlight()).isTrue();
        assertThat(SUCCESS.isInFlight()).isFalse();
        assertThat(EXPIRED.isInFlight()).isFalse();
    }

    @Test
    void illegalTransitionThrows() {
        Payment p = Payment.initiate("k", "i", "o", "c", 100, "INR");
        assertThatThrownBy(() -> PaymentTransitions.apply(p, SUCCESS))
                .isInstanceOf(IllegalStateException.class);
    }
}
