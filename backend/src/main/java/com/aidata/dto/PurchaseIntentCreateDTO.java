package com.aidata.dto;

import lombok.Data;

@Data
public class PurchaseIntentCreateDTO {
    private Long listingId;
    private String buyerName;
    private String buyerEmail;
    private String buyerOrg;
    private String useCase;
    private String message;
}
