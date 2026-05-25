package com.aidata.payment;

import java.time.LocalDateTime;

public record CallbackResult(
        String providerName,
        String paymentNo,
        PaymentStatus status,
        LocalDateTime paidAt,
        String rawPayload
) {
}
