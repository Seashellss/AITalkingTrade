package com.aidata.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ListingPublishDTO {
    private Long conversationId;
    private String title;
    private String summary;
    private String category;
    private String tags;
    private String useCase;
    private BigDecimal askPrice;
}
