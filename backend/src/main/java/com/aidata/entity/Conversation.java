package com.aidata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_conversation")
public class Conversation {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String title;
    private String aiPlatform;
    private Integer uploadType;
    private String originalContent;
    private String desensitizedContent;
    private Integer status;
    private Integer isDesensitized;
    private Integer authorizedForSale;
    private LocalDateTime authorizedAt;
    private LocalDateTime lastExportedAt;
    private BigDecimal qualityScore;
    private String language;
    private String domain;
    private String tags;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
