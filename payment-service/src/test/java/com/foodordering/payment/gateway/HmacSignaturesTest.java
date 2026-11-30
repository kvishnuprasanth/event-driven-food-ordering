package com.foodordering.payment.gateway;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HmacSignaturesTest {

    private static final String SECRET = "whsec_test";
    private static final String BODY = "{\"event\":\"payment.captured\"}";

    @Test
    void acceptsCorrectSignature() {
        String sig = HmacSignatures.hmacSha256Hex(SECRET, BODY);
        assertThat(HmacSignatures.matches(SECRET, BODY, sig)).isTrue();
    }

    @Test
    void rejectsTamperedBody() {
        String sig = HmacSignatures.hmacSha256Hex(SECRET, BODY);
        assertThat(HmacSignatures.matches(SECRET, BODY.replace("captured", "failed"), sig)).isFalse();
    }

    @Test
    void rejectsMissingSignatureOrSecret() {
        assertThat(HmacSignatures.matches(SECRET, BODY, null)).isFalse();
        assertThat(HmacSignatures.matches("", BODY, "abc")).isFalse();
    }
}
