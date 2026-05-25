package com.aidata.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UserVO {
    private Long id;
    private String account;
    private String nickname;
    private String avatarUrl;
    private String phone;
    private BigDecimal walletBalance;
    private BigDecimal totalIncome;
    private Integer totalUploads;
    private Integer totalSales;
    private Integer status;
}
