package com.aidata.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PurchaseIntentVO {
    private Long id;
    private Long listingId;
    private Long conversationId;
    private String listingTitle;
    private String buyerName;
    private String buyerEmail;
    private String buyerOrg;
    private String useCase;
    private String message;
    private Integer status;
    private String statusDesc;
    private LocalDateTime createdAt;
}
