package com.aidata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_purchase_intent")
public class PurchaseIntent {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long listingId;
    private Long conversationId;
    private Long sellerUserId;
    private String buyerName;
    private String buyerEmail;
    private String buyerOrg;
    private String useCase;
    private String message;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
