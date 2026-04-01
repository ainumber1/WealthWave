package com.wealthwave.portfolio.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderRecord {
    private Long id;
    private Long portfolioId;
    private Long assetId;
    private String type;
    private String side;
    private BigDecimal quantity;
    private BigDecimal price;
    private String status;
    private String triggerType;
    private BigDecimal triggerPrice;
    private BigDecimal stopLossPrice;
    private BigDecimal takeProfitPrice;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
