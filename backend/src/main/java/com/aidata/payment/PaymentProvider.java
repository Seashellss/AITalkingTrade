package com.aidata.payment;

public interface PaymentProvider {

    String name();

    PrepayResult createPrepay(PrepayRequest request);

    CallbackResult verifyAndParseCallback(CallbackContext context);

    PaymentStatus queryStatus(String paymentNo);
}
