package com.aidata.vo;

import lombok.Data;

@Data
public class PayResultVO {
    private Long orderId;
    private Integer orderStatus;
    private String orderStatusDesc;
    private String provider;
    private String paymentNo;
    private String payUrl;
    private String qrCodeData;
    private String clientSecret;
    private boolean alreadyPaid;
}
