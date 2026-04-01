package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MarketAssetView {
    private String ticker;
    private String name;
    private String market;
    private String assetType;
    private MarketQuoteResponse quote;
}
