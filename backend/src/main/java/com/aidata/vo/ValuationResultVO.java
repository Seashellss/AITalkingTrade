package com.aidata.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ValuationResultVO {
    private Long id;
    private Long conversationId;
    private Integer infoDensityScore;
    private Integer logicScore;
    private Integer professionalScore;
    private Integer innovationScore;
    private Integer completenessScore;
    private Integer totalScore;
    private BigDecimal estimatedPrice;
    private String evaluationSummary;
    private Integer status;
    private String statusDesc;
    private LocalDateTime createdAt;
}
