package com.aidata.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MockPaymentProviderTest {

    private MockPaymentProvider provider;

    @BeforeEach
    void setUp() {
        provider = new MockPaymentProvider();
        ReflectionTestUtils.setField(provider, "autoPay", true);
    }

    @Test
    void createPrepayShouldReturnAlreadyPaidWhenAutoPay() {
        PrepayRequest request = sampleRequest();

        PrepayResult result = provider.createPrepay(request);

        assertThat(result.providerName()).isEqualTo("mock");
        assertThat(result.alreadyPaid()).isTrue();
        assertThat(result.paymentNo()).startsWith("MOCK-").hasSize(21);
        assertThat(result.payUrl()).isNull();
    }

    @Test
    void createPrepayShouldReturnPendingWhenAutoPayDisabled() {
        ReflectionTestUtils.setField(provider, "autoPay", false);

        PrepayResult result = provider.createPrepay(sampleRequest());

        assertThat(result.alreadyPaid()).isFalse();
        assertThat(result.paymentNo()).startsWith("MOCK-");
    }

    @Test
    void verifyCallbackShouldParseSuccessPayload() {
        String json = "{\"paymentNo\":\"MOCK-ABC\",\"status\":\"SUCCESS\"}";
        CallbackContext context = new CallbackContext(Map.of(), json.getBytes(StandardCharsets.UTF_8), "application/json");

        CallbackResult result = provider.verifyAndParseCallback(context);

        assertThat(result.providerName()).isEqualTo("mock");
        assertThat(result.paymentNo()).isEqualTo("MOCK-ABC");
        assertThat(result.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(result.paidAt()).isNotNull();
    }

    @Test
    void verifyCallbackShouldDefaultStatusToSuccess() {
        String json = "{\"paymentNo\":\"MOCK-XYZ\"}";
        CallbackContext context = new CallbackContext(Map.of(), json.getBytes(StandardCharsets.UTF_8), "application/json");

        CallbackResult result = provider.verifyAndParseCallback(context);
        assertThat(result.status()).isEqualTo(PaymentStatus.SUCCESS);
    }

    @Test
    void verifyCallbackShouldRejectEmptyBody() {
        CallbackContext context = new CallbackContext(Map.of(), new byte[0], "application/json");
        assertThatThrownBy(() -> provider.verifyAndParseCallback(context))
                .isInstanceOf(PaymentSignatureException.class);
    }

    @Test
    void verifyCallbackShouldRejectInvalidJson() {
        CallbackContext context = new CallbackContext(Map.of(), "not json".getBytes(StandardCharsets.UTF_8), "text/plain");
        assertThatThrownBy(() -> provider.verifyAndParseCallback(context))
                .isInstanceOf(PaymentSignatureException.class);
    }

    @Test
    void verifyCallbackShouldRejectMissingPaymentNo() {
        String json = "{\"status\":\"SUCCESS\"}";
        CallbackContext context = new CallbackContext(Map.of(), json.getBytes(StandardCharsets.UTF_8), "application/json");
        assertThatThrownBy(() -> provider.verifyAndParseCallback(context))
                .isInstanceOf(PaymentSignatureException.class)
                .hasMessageContaining("paymentNo");
    }

    @Test
    void queryStatusShouldReturnSuccessUnderAutoPay() {
        assertThat(provider.queryStatus("MOCK-ABC")).isEqualTo(PaymentStatus.SUCCESS);

        ReflectionTestUtils.setField(provider, "autoPay", false);
        assertThat(provider.queryStatus("MOCK-ABC")).isEqualTo(PaymentStatus.PENDING);
    }

    private PrepayRequest sampleRequest() {
        return new PrepayRequest(
                1L,
                new BigDecimal("9.99"),
                "CNY",
                "test order",
                7L,
                LocalDateTime.now().plusMinutes(30),
                "http://localhost/api/payment/callback/mock",
                "127.0.0.1"
        );
    }
}
