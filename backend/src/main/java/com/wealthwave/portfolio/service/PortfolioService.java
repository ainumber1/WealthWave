package com.wealthwave.portfolio.service;

import com.wealthwave.portfolio.domain.Portfolio;
import com.wealthwave.portfolio.dto.CreatePortfolioRequest;
import com.wealthwave.portfolio.dto.HoldingQuery;
import com.wealthwave.portfolio.dto.HoldingView;
import com.wealthwave.portfolio.dto.PageResponse;
import com.wealthwave.portfolio.dto.PortfolioSummaryView;

import java.util.List;

public interface PortfolioService {
    Portfolio createPortfolio(CreatePortfolioRequest request);

    List<PortfolioSummaryView> listPortfolios();

    PortfolioSummaryView getPortfolioDetail(Long id);

    PageResponse<HoldingView> listHoldings(HoldingQuery query);

    HoldingView removeHolding(Long portfolioId, String ticker);
}
