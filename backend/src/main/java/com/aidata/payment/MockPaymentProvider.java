package com.aidata.payment;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "payment.providers.mock.enabled", havingValue = "true", matchIfMissing = true)
public class MockPaymentProvider implements PaymentProvider {

    public static final String PROVIDER_NAME = "mock";

    @Value("${payment.providers.mock.auto-pay:true}")
    private boolean autoPay;

    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public PrepayResult createPrepay(PrepayRequest request) {
        String paymentNo = "MOCK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        if (autoPay) {
            return PrepayResult.mockPaid(paymentNo);
        }
        return new PrepayResult(PROVIDER_NAME, paymentNo, null, null, null, false, null);
    }

    @Override
    public CallbackResult verifyAndParseCallback(CallbackContext context) {
        if (context == null || context.rawBody() == null || context.rawBody().length == 0) {
            throw new PaymentSignatureException("Mock callback body is empty");
        }
        String body = new String(context.rawBody(), StandardCharsets.UTF_8);
        JSONObject payload;
        try {
            payload = JSON.parseObject(body);
        } catch (Exception e) {
            throw new PaymentSignatureException("Mock callback body is not valid JSON: " + body, e);
        }

        String paymentNo = payload.getString("paymentNo");
        if (paymentNo == null || paymentNo.isBlank()) {
            throw new PaymentSignatureException("Mock callback missing paymentNo");
        }
        PaymentStatus status = parseStatus(payload.getString("status"));
        LocalDateTime paidAt = status == PaymentStatus.SUCCESS ? LocalDateTime.now() : null;
        return new CallbackResult(PROVIDER_NAME, paymentNo, status, paidAt, body);
    }

    @Override
    public PaymentStatus queryStatus(String paymentNo) {
        return autoPay ? PaymentStatus.SUCCESS : PaymentStatus.PENDING;
    }

    private PaymentStatus parseStatus(String raw) {
        if (raw == null) {
            return PaymentStatus.SUCCESS;
        }
        try {
            return PaymentStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return PaymentStatus.SUCCESS;
        }
    }
}
