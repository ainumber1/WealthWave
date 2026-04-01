package com.wealthwave.portfolio.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Holding {
    private Long id;
    private Long portfolioId;
    private Long assetId;
    private BigDecimal quantity;
    private BigDecimal avgPrice;
    private BigDecimal cost;
    private LocalDateTime updatedAt;
}
