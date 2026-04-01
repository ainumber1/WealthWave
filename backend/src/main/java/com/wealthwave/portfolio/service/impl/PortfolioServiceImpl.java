package com.wealthwave.portfolio.service.impl;

import com.wealthwave.portfolio.common.BusinessException;
import com.wealthwave.portfolio.domain.Asset;
import com.wealthwave.portfolio.domain.Holding;
import com.wealthwave.portfolio.domain.Portfolio;
import com.wealthwave.portfolio.domain.PortfolioSnapshot;
import com.wealthwave.portfolio.dto.AllocationView;
import com.wealthwave.portfolio.dto.CreatePortfolioRequest;
import com.wealthwave.portfolio.dto.HoldingQuery;
import com.wealthwave.portfolio.dto.HoldingView;
import com.wealthwave.portfolio.dto.PageResponse;
import com.wealthwave.portfolio.dto.PerformancePointView;
import com.wealthwave.portfolio.dto.PortfolioSummaryView;
import com.wealthwave.portfolio.mapper.AssetMapper;
import com.wealthwave.portfolio.mapper.HoldingMapper;
import com.wealthwave.portfolio.mapper.PortfolioMapper;
import com.wealthwave.portfolio.mapper.PortfolioSnapshotMapper;
import com.wealthwave.portfolio.service.MarketDataService;
import com.wealthwave.portfolio.service.PortfolioService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PortfolioServiceImpl implements PortfolioService {

    private final PortfolioMapper portfolioMapper;
    private final HoldingMapper holdingMapper;
    private final AssetMapper assetMapper;
    private final PortfolioSnapshotMapper portfolioSnapshotMapper;
    private final com.wealthwave.portfolio.mapper.TradeRecordMapper tradeRecordMapper;
    private final MarketDataService marketDataService;

    @Override
    @Transactional
    public Portfolio createPortfolio(CreatePortfolioRequest request) {
        Portfolio portfolio = new Portfolio();
        portfolio.setName(request.getName());
        portfolio.setDescription(request.getDescription());
        portfolio.setCash(request.getCash() == null ? BigDecimal.ZERO : request.getCash());
        portfolioMapper.insert(portfolio);
        return portfolio;
    }

    @Override
    public List<PortfolioSummaryView> listPortfolios() {
        return portfolioMapper.findAll().stream()
                .sorted(Comparator.comparing(Portfolio::getId))
                .map(this::buildSummary)
                .toList();
    }

    @Override
    public PortfolioSummaryView getPortfolioDetail(Long id) {
        Portfolio portfolio = portfolioMapper.findById(id);
        if (portfolio == null) {
            throw new BusinessException("Portfolio not found");
        }
        return buildSummary(portfolio);
    }

    @Override
    public PageResponse<HoldingView> listHoldings(HoldingQuery query) {
        int page = Math.max(query.getPage(), 1);
        int pageSize = Math.max(query.getPageSize(), 1);
        int offset = (page - 1) * pageSize;
        long total = holdingMapper.countPage(query.getPortfolioId(), query.getAssetType(), query.getTicker());
        List<HoldingView> records = holdingMapper.findPage(query.getPortfolioId(), query.getAssetType(), query.getTicker(), offset, pageSize)
                .stream()
                .map(this::toHoldingView)
                .toList();
        return PageResponse.<HoldingView>builder()
                .records(records)
                .total(total)
                .page(page)
                .pageSize(pageSize)
                .build();
    }

    @Override
    @Transactional
    public HoldingView removeHolding(Long portfolioId, String ticker) {
        Portfolio portfolio = portfolioMapper.findById(portfolioId);
        if (portfolio == null) {
            throw new BusinessException("Portfolio not found");
        }
        Holding holding = holdingMapper.findByPortfolioIdAndTicker(portfolioId, ticker.toUpperCase());
        if (holding == null) {
            throw new BusinessException("Holding not found");
        }
        Asset asset = assetMapper.findById(holding.getAssetId());
        BigDecimal currentPrice = marketDataService.getQuote(asset.getTicker()).getPrice();
        BigDecimal proceeds = currentPrice.multiply(holding.getQuantity());
        portfolioMapper.updateCash(portfolioId, portfolio.getCash().add(proceeds));

        com.wealthwave.portfolio.domain.TradeRecord record = new com.wealthwave.portfolio.domain.TradeRecord();
        record.setPortfolioId(portfolioId);
        record.setAssetId(asset.getId());
        record.setType("SELL");
        record.setQuantity(holding.getQuantity());
        record.setPrice(currentPrice);
        record.setFee(BigDecimal.ZERO);
        record.setAmount(proceeds);
        record.setRealizedProfit(proceeds.subtract(holding.getCost()));
        record.setTradeTime(java.time.LocalDateTime.now());
        tradeRecordMapper.insert(record);

        holdingMapper.deleteById(holding.getId());
        Holding removed = new Holding();
        removed.setAssetId(asset.getId());
        removed.setQuantity(BigDecimal.ZERO);
        removed.setAvgPrice(BigDecimal.ZERO);
        removed.setCost(BigDecimal.ZERO);
        return buildHoldingView(removed, asset, currentPrice);
    }

    private PortfolioSummaryView buildSummary(Portfolio portfolio) {
        List<Holding> holdings = holdingMapper.findByPortfolioId(portfolio.getId());
        List<HoldingView> holdingViews = new ArrayList<>();
        BigDecimal holdingsValue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        Map<String, BigDecimal> allocationMap = new java.util.LinkedHashMap<>();

        for (Holding holding : holdings) {
            Asset asset = assetMapper.findById(holding.getAssetId());
            BigDecimal currentPrice = marketDataService.getQuote(asset.getTicker()).getPrice();
            BigDecimal marketValue = currentPrice.multiply(holding.getQuantity());
            BigDecimal profit = marketValue.subtract(holding.getCost());
            BigDecimal profitRate = holding.getCost().compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : profit.divide(holding.getCost(), 4, RoundingMode.HALF_UP);

            holdingsValue = holdingsValue.add(marketValue);
            totalCost = totalCost.add(holding.getCost());
            allocationMap.merge(asset.getAssetType(), marketValue, BigDecimal::add);

            holdingViews.add(HoldingView.builder()
                    .ticker(asset.getTicker())
                    .assetName(asset.getName())
                    .assetType(asset.getAssetType())
                    .quantity(holding.getQuantity())
                    .avgPrice(holding.getAvgPrice())
                    .cost(holding.getCost())
                    .currentPrice(currentPrice)
                    .marketValue(marketValue)
                    .profit(profit)
                    .profitRate(profitRate)
                    .build());
        }

        BigDecimal totalValue = holdingsValue.add(portfolio.getCash());
        BigDecimal portfolioCost = totalCost.add(portfolio.getCash());
        BigDecimal profit = totalValue.subtract(portfolioCost);
        BigDecimal profitRate = portfolioCost.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : profit.divide(portfolioCost, 4, RoundingMode.HALF_UP);
        BigDecimal totalHoldingsValue = holdingsValue;

        persistSnapshot(portfolio, totalValue, portfolioCost);

        List<AllocationView> allocations = allocationMap.entrySet().stream()
                .map(entry -> new AllocationView(
                        entry.getKey(),
                        entry.getValue(),
                        totalHoldingsValue.compareTo(BigDecimal.ZERO) == 0
                                ? BigDecimal.ZERO
                                : entry.getValue().divide(totalHoldingsValue, 4, RoundingMode.HALF_UP)))
                .toList();

        return PortfolioSummaryView.builder()
                .id(portfolio.getId())
                .name(portfolio.getName())
                .description(portfolio.getDescription())
                .cash(portfolio.getCash())
                .holdingsValue(holdingsValue)
                .totalValue(totalValue)
                .cost(portfolioCost)
                .profit(profit)
                .profitRate(profitRate)
                .holdings(holdingViews)
                .allocations(allocations)
                .performance(loadPerformance(portfolio.getId(), totalValue))
                .build();
    }

    private HoldingView toHoldingView(Holding holding) {
        Asset asset = assetMapper.findById(holding.getAssetId());
        BigDecimal currentPrice = marketDataService.getQuote(asset.getTicker()).getPrice();
        return buildHoldingView(holding, asset, currentPrice);
    }

    private HoldingView buildHoldingView(Holding holding, Asset asset, BigDecimal currentPrice) {
        BigDecimal quantity = holding.getQuantity() == null ? BigDecimal.ZERO : holding.getQuantity();
        BigDecimal cost = holding.getCost() == null ? BigDecimal.ZERO : holding.getCost();
        BigDecimal marketValue = currentPrice.multiply(quantity);
        BigDecimal profit = marketValue.subtract(cost);
        BigDecimal profitRate = cost.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : profit.divide(cost, 4, RoundingMode.HALF_UP);
        return HoldingView.builder()
                .ticker(asset.getTicker())
                .assetName(asset.getName())
                .assetType(asset.getAssetType())
                .quantity(quantity)
                .avgPrice(holding.getAvgPrice() == null ? BigDecimal.ZERO : holding.getAvgPrice())
                .cost(cost)
                .currentPrice(currentPrice)
                .marketValue(marketValue)
                .profit(profit)
                .profitRate(profitRate)
                .build();
    }

    private void persistSnapshot(Portfolio portfolio, BigDecimal totalValue, BigDecimal totalCost) {
        PortfolioSnapshot snapshot = new PortfolioSnapshot();
        snapshot.setPortfolioId(portfolio.getId());
        snapshot.setSnapshotDate(LocalDate.now());
        snapshot.setTotalValue(totalValue);
        snapshot.setTotalCost(totalCost);
        snapshot.setCash(portfolio.getCash());
        portfolioSnapshotMapper.upsert(snapshot);
    }

    private List<PerformancePointView> loadPerformance(Long portfolioId, BigDecimal currentValue) {
        List<PortfolioSnapshot> snapshots = portfolioSnapshotMapper.findRecentByPortfolioId(portfolioId, 7);
        if (snapshots.isEmpty()) {
            snapshots = new ArrayList<>();
            for (int i = 6; i >= 0; i--) {
                BigDecimal multiplier = BigDecimal.valueOf(94 + i).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
                PortfolioSnapshot snapshot = new PortfolioSnapshot();
                snapshot.setSnapshotDate(LocalDate.now().minusDays(i));
                snapshot.setTotalValue(currentValue.multiply(multiplier));
                snapshots.add(snapshot);
            }
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");
        return snapshots.stream()
                .sorted(Comparator.comparing(PortfolioSnapshot::getSnapshotDate))
                .map(item -> new PerformancePointView(formatter.format(item.getSnapshotDate()), item.getTotalValue()))
                .collect(Collectors.toList());
    }
}
