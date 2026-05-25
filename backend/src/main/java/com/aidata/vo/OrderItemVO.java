package com.aidata.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItemVO {
    private Long id;
    private Long listingId;
    private Long conversationId;
    private Long sellerUserId;
    private String titleSnapshot;
    private BigDecimal unitPrice;
    private BigDecimal platformFee;
    private BigDecimal sellerAmount;
}
