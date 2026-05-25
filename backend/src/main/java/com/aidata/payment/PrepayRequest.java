package com.aidata.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PrepayRequest(
        Long orderId,
        BigDecimal amount,
        String currency,
        String subject,
        Long buyerUserId,
        LocalDateTime expiresAt,
        String notifyUrl,
        String clientIp
) {
}
