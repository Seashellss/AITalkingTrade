package com.aidata.payment;

import com.aidata.config.PaymentProperties;
import com.aidata.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentProviderRegistryTest {

    @Test
    void shouldReturnProviderByName() {
        PaymentProviderRegistry registry = newRegistry("mock", new StubProvider("mock"), new StubProvider("wechat"));

        assertThat(registry.get("mock").name()).isEqualTo("mock");
        assertThat(registry.get("wechat").name()).isEqualTo("wechat");
    }

    @Test
    void shouldFallBackToDefaultWhenNameBlank() {
        PaymentProviderRegistry registry = newRegistry("wechat", new StubProvider("mock"), new StubProvider("wechat"));

        assertThat(registry.get(null).name()).isEqualTo("wechat");
        assertThat(registry.get("  ").name()).isEqualTo("wechat");
        assertThat(registry.getDefault().name()).isEqualTo("wechat");
    }

    @Test
    void shouldThrowWhenNameUnknown() {
        PaymentProviderRegistry registry = newRegistry("mock", new StubProvider("mock"));
        assertThatThrownBy(() -> registry.get("stripe"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("stripe");
    }

    @Test
    void availableProvidersShouldListAllRegistered() {
        PaymentProviderRegistry registry = newRegistry("mock", new StubProvider("mock"), new StubProvider("wechat"));
        assertThat(registry.availableProviders()).containsExactlyInAnyOrder("mock", "wechat");
    }

    private PaymentProviderRegistry newRegistry(String defaultProvider, PaymentProvider... providers) {
        PaymentProperties props = new PaymentProperties();
        props.setDefaultProvider(defaultProvider);
        return new PaymentProviderRegistry(List.of(providers), props);
    }

    private static class StubProvider implements PaymentProvider {
        private final String name;

        StubProvider(String name) {
            this.name = name;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public PrepayResult createPrepay(PrepayRequest request) {
            return PrepayResult.mockPaid("STUB");
        }

        @Override
        public CallbackResult verifyAndParseCallback(CallbackContext context) {
            return null;
        }

        @Override
        public PaymentStatus queryStatus(String paymentNo) {
            return PaymentStatus.PENDING;
        }
    }
}
