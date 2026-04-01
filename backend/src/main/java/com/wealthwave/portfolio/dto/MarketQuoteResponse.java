package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class MarketQuoteResponse {
    private String ticker;
    private BigDecimal price;
    private BigDecimal changePercent;
    private LocalDateTime asOf;
    private boolean fallback;
}
