package com.wealthwave.portfolio.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TradeRecord {
    private Long id;
    private Long portfolioId;
    private Long assetId;
    private String type;
    private BigDecimal quantity;
    private BigDecimal price;
    private BigDecimal fee;
    private BigDecimal amount;
    private BigDecimal realizedProfit;
    private LocalDateTime tradeTime;
    private LocalDateTime createdAt;
}
