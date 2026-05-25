package com.aidata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_valuation_result")
public class ValuationResult {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private Long userId;
    private Integer infoDensityScore;
    private Integer logicScore;
    private Integer professionalScore;
    private Integer innovationScore;
    private Integer completenessScore;
    private Integer totalScore;
    private BigDecimal estimatedPrice;
    private String valuationDetail;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
