package com.wealthwave.portfolio.controller;

import com.wealthwave.portfolio.common.ApiResponse;
import com.wealthwave.portfolio.domain.Portfolio;
import com.wealthwave.portfolio.dto.CreatePortfolioRequest;
import com.wealthwave.portfolio.dto.HoldingQuery;
import com.wealthwave.portfolio.dto.HoldingView;
import com.wealthwave.portfolio.dto.PageResponse;
import com.wealthwave.portfolio.dto.PortfolioSummaryView;
import com.wealthwave.portfolio.service.PortfolioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/portfolios")
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioService portfolioService;

    @PostMapping
    public ApiResponse<Portfolio> create(@Valid @RequestBody CreatePortfolioRequest request) {
        return ApiResponse.success("Portfolio created", portfolioService.createPortfolio(request));
    }

    @GetMapping
    public ApiResponse<List<PortfolioSummaryView>> list() {
        return ApiResponse.success("portfolio list", portfolioService.listPortfolios());
    }

    @GetMapping("/{id}")
    public ApiResponse<PortfolioSummaryView> detail(@PathVariable Long id) {
        return ApiResponse.success("portfolio detail", portfolioService.getPortfolioDetail(id));
    }

    @GetMapping("/{id}/holdings")
    public ApiResponse<PageResponse<HoldingView>> holdings(@PathVariable Long id,
                                                           @RequestParam(required = false) String assetType,
                                                           @RequestParam(required = false) String ticker,
                                                           @RequestParam(defaultValue = "1") Integer page,
                                                           @RequestParam(defaultValue = "10") Integer pageSize) {
        HoldingQuery query = new HoldingQuery();
        query.setPortfolioId(id);
        query.setAssetType(assetType);
        query.setTicker(ticker);
        query.setPage(page);
        query.setPageSize(pageSize);
        return ApiResponse.success("holding page", portfolioService.listHoldings(query));
    }

    @DeleteMapping("/{portfolioId}/holdings/{ticker}")
    public ApiResponse<HoldingView> deleteHolding(@PathVariable Long portfolioId, @PathVariable String ticker) {
        return ApiResponse.success("Holding liquidated", portfolioService.removeHolding(portfolioId, ticker));
    }
}
