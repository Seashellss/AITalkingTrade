package com.aidata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_order_item")
public class OrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long listingId;
    private Long conversationId;
    private Long sellerUserId;
    private String titleSnapshot;
    private BigDecimal unitPrice;
    private BigDecimal platformFee;
    private BigDecimal sellerAmount;
    private LocalDateTime createdAt;
}
