package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class HoldingView {
    private String ticker;
    private String assetName;
    private String assetType;
    private BigDecimal quantity;
    private BigDecimal avgPrice;
    private BigDecimal cost;
    private BigDecimal currentPrice;
    private BigDecimal marketValue;
    private BigDecimal profit;
    private BigDecimal profitRate;
}
