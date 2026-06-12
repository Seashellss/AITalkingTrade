package com.aidata.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ConversationVO {
    private Long id;
    private String title;
    private String aiPlatform;
    private Integer uploadType;
    private String uploadTypeDesc;
    private Integer status;
    private String statusDesc;
    private Integer isDesensitized;
    private Integer authorizedForSale;
    private LocalDateTime authorizedAt;
    private LocalDateTime lastExportedAt;
    private java.math.BigDecimal qualityScore;
    private String language;
    private String domain;
    private String tags;
    private Integer roundCount;
    private String contentPreview;
    private String originalContent;
    private String desensitizedContent;
    private LocalDateTime createdAt;
    private List<RoundVO> rounds;
    private ValuationResultVO valuation;

    @Data
    public static class RoundVO {
        private Integer roundNo;
        private String role;
        private String content;
    }
}
