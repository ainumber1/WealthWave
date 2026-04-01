package com.wealthwave.portfolio.service;

import com.wealthwave.portfolio.dto.MarketQuoteResponse;
import com.wealthwave.portfolio.dto.MarketAssetView;
import com.wealthwave.portfolio.dto.MarketSeriesView;

import java.util.List;

public interface MarketDataService {
    MarketQuoteResponse getQuote(String ticker);

    List<MarketAssetView> listTradableAssets();

    MarketSeriesView getSeries(String ticker);
}
