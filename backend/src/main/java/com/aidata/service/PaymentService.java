package com.aidata.service;

import com.aidata.payment.CallbackContext;
import com.aidata.vo.PayResultVO;

public interface PaymentService {

    PayResultVO pay(Long buyerUserId, Long orderId, String providerName, String clientIp);

    void handleCallback(String providerName, CallbackContext context);
}
