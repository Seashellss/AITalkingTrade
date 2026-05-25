package com.aidata.payment;

public record PrepayResult(
        String providerName,
        String paymentNo,
        String payUrl,
        String qrCodeData,
        String clientSecret,
        boolean alreadyPaid,
        String rawResponse
) {

    public static PrepayResult mockPaid(String paymentNo) {
        return new PrepayResult("mock", paymentNo, null, null, null, true, null);
    }
}
