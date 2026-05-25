package com.aidata.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordUtilTest {

    @Test
    void shouldProduceVerifiableHashEachTime() {
        String hashedOnce = PasswordUtil.hashPassword("secret-pass-1");
        String hashedTwice = PasswordUtil.hashPassword("secret-pass-1");

        assertThat(hashedOnce).isNotEqualTo(hashedTwice);
        assertThat(PasswordUtil.matches("secret-pass-1", hashedOnce)).isTrue();
        assertThat(PasswordUtil.matches("secret-pass-1", hashedTwice)).isTrue();
    }

    @Test
    void shouldRejectWrongPassword() {
        String hashed = PasswordUtil.hashPassword("real-pass");
        assertThat(PasswordUtil.matches("real-pass-but-typo", hashed)).isFalse();
    }

    @Test
    void shouldRejectBlankOrNullInputs() {
        String hashed = PasswordUtil.hashPassword("real-pass");
        assertThat(PasswordUtil.matches(null, hashed)).isFalse();
        assertThat(PasswordUtil.matches("", hashed)).isFalse();
        assertThat(PasswordUtil.matches("real-pass", null)).isFalse();
        assertThat(PasswordUtil.matches("real-pass", "")).isFalse();
    }

    @Test
    void shouldRejectStoredHashWithInvalidFormat() {
        assertThat(PasswordUtil.matches("real-pass", "not-a-valid-hash")).isFalse();
        assertThat(PasswordUtil.matches("real-pass", "wrong$algo$salt$hash")).isFalse();
    }

    @Test
    void shouldRejectBlankPlainPasswordWhenHashing() {
        assertThatThrownBy(() -> PasswordUtil.hashPassword(""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PasswordUtil.hashPassword(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
