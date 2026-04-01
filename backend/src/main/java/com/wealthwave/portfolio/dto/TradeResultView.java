package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class TradeResultView {
    private HoldingView holding;
    private BigDecimal profit;
    private BigDecimal cash;
}
