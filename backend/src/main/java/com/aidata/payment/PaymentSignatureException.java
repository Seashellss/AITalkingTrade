package com.aidata.payment;

public class PaymentSignatureException extends RuntimeException {

    public PaymentSignatureException(String message) {
        super(message);
    }

    public PaymentSignatureException(String message, Throwable cause) {
        super(message, cause);
    }
}
