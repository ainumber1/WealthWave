package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MarketSeriesView {
    private String ticker;
    private Integer intervalMinutes;
    private boolean fallback;
    private List<MarketCandleView> candles;
}
