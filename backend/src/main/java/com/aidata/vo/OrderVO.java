package com.aidata.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderVO {
    private Long id;
    private Long buyerUserId;
    private Integer status;
    private String statusDesc;
    private BigDecimal totalAmount;
    private String currency;
    private String paymentProvider;
    private String paymentNo;
    private LocalDateTime paidAt;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<OrderItemVO> items;
}
