package com.aidata.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Data
@Component
@ConfigurationProperties(prefix = "trade")
public class TradeProperties {

    private BigDecimal platformFeeRate = new BigDecimal("0.10");

    private int orderExpireMinutes = 30;

    private int downloadLimitPerOrder = 5;

    private String defaultCurrency = "CNY";
}
