package com.aidata.service;

import java.time.LocalDateTime;

public interface WalletService {

    boolean onOrderPaid(Long orderId, String provider, String paymentNo, LocalDateTime paidAt);
}
