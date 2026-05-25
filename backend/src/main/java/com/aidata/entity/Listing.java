package com.aidata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_listing")
public class Listing {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private Long sellerUserId;
    private String title;
    private String summary;
    private String category;
    private String tags;
    private String useCase;
    private String deliveryFormat;
    private BigDecimal askPrice;
    private BigDecimal qualityScore;
    private Integer roundCount;
    private Integer intentCount;
    private Integer status;
    private LocalDateTime publishedAt;
    private LocalDateTime lastInquiredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
