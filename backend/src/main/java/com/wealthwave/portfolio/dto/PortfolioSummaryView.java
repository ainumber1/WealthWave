package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class PortfolioSummaryView {
    private Long id;
    private String name;
    private String description;
    private BigDecimal cash;
    private BigDecimal holdingsValue;
    private BigDecimal totalValue;
    private BigDecimal cost;
    private BigDecimal profit;
    private BigDecimal profitRate;
    private List<HoldingView> holdings;
    private List<PerformancePointView> performance;
    private List<AllocationView> allocations;
}
