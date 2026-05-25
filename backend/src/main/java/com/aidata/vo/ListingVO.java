package com.aidata.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ListingVO {
    private Long id;
    private Long conversationId;
    private Long sellerUserId;
    private String sellerDisplayName;
    private String title;
    private String summary;
    private String category;
    private List<String> tags;
    private String useCase;
    private String deliveryFormat;
    private BigDecimal askPrice;
    private BigDecimal qualityScore;
    private Integer roundCount;
    private Integer intentCount;
    private Integer status;
    private String statusDesc;
    private LocalDateTime publishedAt;
    private LocalDateTime lastInquiredAt;
    private LocalDateTime createdAt;
    private String aiPlatform;
    private String contentPreview;
    private String desensitizedContent;
    private ValuationResultVO valuation;
}
