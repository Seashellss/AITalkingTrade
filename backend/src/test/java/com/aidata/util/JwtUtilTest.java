package com.aidata.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 60_000L);
    }

    @Test
    void shouldRoundTripUserId() {
        String token = jwtUtil.generateToken(42L);

        assertThat(token).isNotBlank();
        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.getUserIdFromToken(token)).isEqualTo(42L);
    }

    @Test
    void shouldRejectTokenSignedWithDifferentSecret() {
        String token = jwtUtil.generateToken(7L);

        JwtUtil another = new JwtUtil();
        ReflectionTestUtils.setField(another, "secret", "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210");
        ReflectionTestUtils.setField(another, "expiration", 60_000L);

        assertThat(another.validateToken(token)).isFalse();
    }

    @Test
    void shouldRejectMalformedToken() {
        assertThat(jwtUtil.validateToken("not-a-jwt")).isFalse();
        assertThat(jwtUtil.validateToken("")).isFalse();
    }

    @Test
    void shouldRejectExpiredToken() throws InterruptedException {
        ReflectionTestUtils.setField(jwtUtil, "expiration", 1L);
        String token = jwtUtil.generateToken(1L);
        Thread.sleep(50);
        assertThat(jwtUtil.validateToken(token)).isFalse();
    }
}
