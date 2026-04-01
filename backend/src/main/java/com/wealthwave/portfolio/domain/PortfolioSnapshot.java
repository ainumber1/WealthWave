package com.wealthwave.portfolio.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PortfolioSnapshot {
    private Long id;
    private Long portfolioId;
    private LocalDate snapshotDate;
    private BigDecimal totalValue;
    private BigDecimal totalCost;
    private BigDecimal cash;
}
