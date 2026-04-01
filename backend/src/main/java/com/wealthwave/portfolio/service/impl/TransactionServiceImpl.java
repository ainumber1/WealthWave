package com.wealthwave.portfolio.service.impl;

import com.wealthwave.portfolio.common.BusinessException;
import com.wealthwave.portfolio.domain.Asset;
import com.wealthwave.portfolio.domain.Holding;
import com.wealthwave.portfolio.domain.Portfolio;
import com.wealthwave.portfolio.domain.TradeRecord;
import com.wealthwave.portfolio.dto.HoldingView;
import com.wealthwave.portfolio.dto.PageResponse;
import com.wealthwave.portfolio.dto.TradeRequest;
import com.wealthwave.portfolio.dto.TradeResultView;
import com.wealthwave.portfolio.dto.TransactionQuery;
import com.wealthwave.portfolio.dto.TransactionView;
import com.wealthwave.portfolio.dto.UpdateTransactionRequest;
import com.wealthwave.portfolio.mapper.AssetMapper;
import com.wealthwave.portfolio.mapper.HoldingMapper;
import com.wealthwave.portfolio.mapper.PortfolioMapper;
import com.wealthwave.portfolio.mapper.TradeRecordMapper;
import com.wealthwave.portfolio.service.AssetService;
import com.wealthwave.portfolio.service.MarketDataService;
import com.wealthwave.portfolio.service.ProtectionOrderService;
import com.wealthwave.portfolio.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final PortfolioMapper portfolioMapper;
    private final AssetMapper assetMapper;
    private final HoldingMapper holdingMapper;
    private final TradeRecordMapper tradeRecordMapper;
    private final AssetService assetService;
    private final MarketDataService marketDataService;
    private final ProtectionOrderService protectionOrderService;

    @Override
    @Transactional
    public TradeResultView buy(TradeRequest request) {
        Portfolio portfolio = requirePortfolio(request.getPortfolioId());
        Asset asset = assetService.getOrCreateByTicker(request.getTicker());
        BigDecimal fee = zeroIfNull(request.getFee());
        BigDecimal tradeAmount = request.getPrice().multiply(request.getQuantity()).add(fee);
        if (portfolio.getCash().compareTo(tradeAmount) < 0) {
            throw new BusinessException("Insufficient cash");
        }

        Holding holding = holdingMapper.findByPortfolioIdAndAssetId(portfolio.getId(), asset.getId());
        if (holding == null) {
            holding = new Holding();
            holding.setPortfolioId(portfolio.getId());
            holding.setAssetId(asset.getId());
            holding.setQuantity(request.getQuantity());
            holding.setCost(tradeAmount);
            holding.setAvgPrice(tradeAmount.divide(request.getQuantity(), 4, RoundingMode.HALF_UP));
            holdingMapper.insert(holding);
        } else {
            BigDecimal newCost = holding.getCost().add(tradeAmount);
            BigDecimal newQuantity = holding.getQuantity().add(request.getQuantity());
            holding.setCost(newCost);
            holding.setQuantity(newQuantity);
            holding.setAvgPrice(newCost.divide(newQuantity, 4, RoundingMode.HALF_UP));
            holdingMapper.update(holding);
        }

        portfolioMapper.updateCash(portfolio.getId(), portfolio.getCash().subtract(tradeAmount));
        insertTradeRecord(
                portfolio.getId(),
                asset.getId(),
                "BUY",
                request.getQuantity(),
                request.getPrice(),
                fee,
                tradeAmount,
                BigDecimal.ZERO,
                request.getTradeTime()
        );
        if (request.getStopLossPrice() != null || request.getTakeProfitPrice() != null) {
            protectionOrderService.createProtectionOrdersForFilledBuy(
                    portfolio.getId(),
                    asset.getTicker(),
                    request.getQuantity(),
                    request.getStopLossPrice(),
                    request.getTakeProfitPrice()
            );
        }
        return TradeResultView.builder()
                .holding(buildHoldingView(holdingMapper.findByPortfolioIdAndAssetId(portfolio.getId(), asset.getId()), asset))
                .cash(portfolio.getCash().subtract(tradeAmount))
                .profit(BigDecimal.ZERO)
                .build();
    }

    @Override
    @Transactional
    public TradeResultView sell(TradeRequest request) {
        Portfolio portfolio = requirePortfolio(request.getPortfolioId());
        Asset asset = assetMapper.findByTicker(request.getTicker().toUpperCase());
        if (asset == null) {
            throw new BusinessException("Asset not found");
        }
        Holding holding = holdingMapper.findByPortfolioIdAndAssetId(portfolio.getId(), asset.getId());
        if (holding == null || holding.getQuantity().compareTo(request.getQuantity()) < 0) {
            throw new BusinessException("Insufficient holdings");
        }

        BigDecimal fee = zeroIfNull(request.getFee());
        BigDecimal realizedProfit = request.getPrice().subtract(holding.getAvgPrice())
                .multiply(request.getQuantity())
                .subtract(fee);
        BigDecimal remainingQuantity = holding.getQuantity().subtract(request.getQuantity());
        BigDecimal remainingCost = holding.getCost().subtract(holding.getAvgPrice().multiply(request.getQuantity()));
        if (remainingQuantity.compareTo(BigDecimal.ZERO) == 0) {
            holdingMapper.deleteById(holding.getId());
        } else {
            holding.setQuantity(remainingQuantity);
            holding.setCost(remainingCost.max(BigDecimal.ZERO));
            holding.setAvgPrice(holding.getCost().compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : holding.getCost().divide(holding.getQuantity(), 4, RoundingMode.HALF_UP));
            holdingMapper.update(holding);
        }

        BigDecimal netCash = request.getPrice().multiply(request.getQuantity()).subtract(fee);
        portfolioMapper.updateCash(portfolio.getId(), portfolio.getCash().add(netCash));
        insertTradeRecord(
                portfolio.getId(),
                asset.getId(),
                "SELL",
                request.getQuantity(),
                request.getPrice(),
                fee,
                netCash,
                realizedProfit,
                request.getTradeTime()
        );

        Holding latestHolding = remainingQuantity.compareTo(BigDecimal.ZERO) == 0
                ? new Holding()
                : holdingMapper.findByPortfolioIdAndAssetId(portfolio.getId(), asset.getId());
        if (remainingQuantity.compareTo(BigDecimal.ZERO) == 0) {
            latestHolding.setAssetId(asset.getId());
            latestHolding.setQuantity(BigDecimal.ZERO);
            latestHolding.setAvgPrice(BigDecimal.ZERO);
            latestHolding.setCost(BigDecimal.ZERO);
        }
        return TradeResultView.builder()
                .holding(buildHoldingView(latestHolding, asset))
                .cash(portfolio.getCash().add(netCash))
                .profit(realizedProfit)
                .build();
    }

    @Override
    public PageResponse<TransactionView> listTransactions(TransactionQuery query) {
        int page = Math.max(query.getPage(), 1);
        int pageSize = Math.max(query.getPageSize(), 1);
        int offset = (page - 1) * pageSize;
        long total = tradeRecordMapper.countPage(query.getPortfolioId(), query.getType(), query.getTicker());
        return PageResponse.<TransactionView>builder()
                .records(tradeRecordMapper.findPage(query.getPortfolioId(), query.getType(), query.getTicker(), offset, pageSize).stream()
                .map(record -> {
                    Asset asset = assetMapper.findById(record.getAssetId());
                    return TransactionView.builder()
                            .id(record.getId())
                            .type(record.getType())
                            .ticker(asset.getTicker())
                            .assetName(asset.getName())
                            .quantity(record.getQuantity())
                            .price(record.getPrice())
                            .amount(record.getAmount())
                            .fee(record.getFee())
                            .realizedProfit(record.getRealizedProfit())
                            .tradeTime(record.getTradeTime())
                            .build();
                })
                .toList())
                .total(total)
                .page(page)
                .pageSize(pageSize)
                .build();
    }

    @Override
    @Transactional
    public TransactionView updateTransaction(Long transactionId, UpdateTransactionRequest request) {
        TradeRecord record = tradeRecordMapper.findById(transactionId);
        if (record == null) {
            throw new BusinessException("Transaction record not found");
        }

        Asset asset = assetService.getOrCreateByTicker(request.getTicker());
        BigDecimal fee = zeroIfNull(request.getFee());
        BigDecimal grossAmount = request.getPrice().multiply(request.getQuantity());

        record.setAssetId(asset.getId());
        record.setType(request.getType().toUpperCase());
        record.setQuantity(request.getQuantity());
        record.setPrice(request.getPrice());
        record.setFee(fee);
        record.setAmount("SELL".equalsIgnoreCase(request.getType()) ? grossAmount.subtract(fee) : grossAmount.add(fee));
        record.setTradeTime(request.getTradeTime());
        if ("BUY".equalsIgnoreCase(request.getType())) {
            record.setRealizedProfit(BigDecimal.ZERO);
        }

        tradeRecordMapper.update(record);
        return TransactionView.builder()
                .id(record.getId())
                .type(record.getType())
                .ticker(asset.getTicker())
                .assetName(asset.getName())
                .quantity(record.getQuantity())
                .price(record.getPrice())
                .amount(record.getAmount())
                .fee(record.getFee())
                .realizedProfit(record.getRealizedProfit())
                .tradeTime(record.getTradeTime())
                .build();
    }

    private void insertTradeRecord(Long portfolioId, Long assetId, String type, BigDecimal quantity, BigDecimal price,
                                   BigDecimal fee, BigDecimal amount, BigDecimal realizedProfit, LocalDateTime tradeTime) {
        TradeRecord record = new TradeRecord();
        record.setPortfolioId(portfolioId);
        record.setAssetId(assetId);
        record.setType(type);
        record.setQuantity(quantity);
        record.setPrice(price);
        record.setFee(fee);
        record.setAmount(amount);
        record.setRealizedProfit(realizedProfit);
        record.setTradeTime(tradeTime == null ? LocalDateTime.now() : tradeTime);
        tradeRecordMapper.insert(record);
    }

    private Portfolio requirePortfolio(Long portfolioId) {
        Portfolio portfolio = portfolioMapper.findById(portfolioId);
        if (portfolio == null) {
            throw new BusinessException("Portfolio not found");
        }
        return portfolio;
    }

    private HoldingView buildHoldingView(Holding holding, Asset asset) {
        BigDecimal currentPrice = marketDataService.getQuote(asset.getTicker()).getPrice();
        BigDecimal marketValue = holding.getQuantity() == null ? BigDecimal.ZERO : currentPrice.multiply(holding.getQuantity());
        BigDecimal cost = holding.getCost() == null ? BigDecimal.ZERO : holding.getCost();
        BigDecimal profit = marketValue.subtract(cost);
        BigDecimal profitRate = cost.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : profit.divide(cost, 4, RoundingMode.HALF_UP);
        return HoldingView.builder()
                .ticker(asset.getTicker())
                .assetName(asset.getName())
                .assetType(asset.getAssetType())
                .quantity(holding.getQuantity() == null ? BigDecimal.ZERO : holding.getQuantity())
                .avgPrice(holding.getAvgPrice() == null ? BigDecimal.ZERO : holding.getAvgPrice())
                .cost(cost)
                .currentPrice(currentPrice)
                .marketValue(marketValue)
                .profit(profit)
                .profitRate(profitRate)
                .build();
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
