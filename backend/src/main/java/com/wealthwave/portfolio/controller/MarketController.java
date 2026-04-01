package com.wealthwave.portfolio.controller;

import com.wealthwave.portfolio.common.ApiResponse;
import com.wealthwave.portfolio.dto.MarketAssetView;
import com.wealthwave.portfolio.dto.MarketQuoteResponse;
import com.wealthwave.portfolio.dto.MarketSeriesView;
import com.wealthwave.portfolio.service.MarketDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/market")
@RequiredArgsConstructor
public class MarketController {

    private final MarketDataService marketDataService;

    @GetMapping("/quote")
    public ApiResponse<MarketQuoteResponse> quote(@RequestParam String ticker) {
        return ApiResponse.success("market quote", marketDataService.getQuote(ticker));
    }

    @GetMapping("/assets")
    public ApiResponse<List<MarketAssetView>> assets() {
        return ApiResponse.success("tradable market assets", marketDataService.listTradableAssets());
    }

    @GetMapping("/series")
    public ApiResponse<MarketSeriesView> series(@RequestParam String ticker) {
        return ApiResponse.success("market candle series", marketDataService.getSeries(ticker));
    }
}
