package com.wealthwave.portfolio.service.impl;

import com.wealthwave.portfolio.domain.Asset;
import com.wealthwave.portfolio.domain.OrderRecord;
import com.wealthwave.portfolio.dto.CreateOrderRequest;
import com.wealthwave.portfolio.dto.CreateProtectionOrderRequest;
import com.wealthwave.portfolio.dto.OrderQuery;
import com.wealthwave.portfolio.dto.OrderView;
import com.wealthwave.portfolio.dto.PageResponse;
import com.wealthwave.portfolio.dto.TradeRequest;
import com.wealthwave.portfolio.common.BusinessException;
import com.wealthwave.portfolio.mapper.AssetMapper;
import com.wealthwave.portfolio.mapper.OrderRecordMapper;
import com.wealthwave.portfolio.service.AssetService;
import com.wealthwave.portfolio.service.MarketDataService;
import com.wealthwave.portfolio.service.OrderService;
import com.wealthwave.portfolio.service.ProtectionOrderService;
import com.wealthwave.portfolio.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRecordMapper orderRecordMapper;
    private final AssetMapper assetMapper;
    private final AssetService assetService;
    private final MarketDataService marketDataService;
    private final TransactionService transactionService;
    private final ProtectionOrderService protectionOrderService;

    @Override
    @Transactional
    public OrderView createOrder(CreateOrderRequest request) {
        Asset asset = assetService.getOrCreateByTicker(request.getTicker());
        OrderRecord orderRecord = new OrderRecord();
        orderRecord.setPortfolioId(request.getPortfolioId());
        orderRecord.setAssetId(asset.getId());
        orderRecord.setType(request.getType().toUpperCase(Locale.ROOT));
        orderRecord.setSide(request.getSide().toUpperCase(Locale.ROOT));
        orderRecord.setQuantity(request.getQuantity());
        orderRecord.setPrice(request.getPrice());
        orderRecord.setTriggerType(request.getTriggerType() == null ? "NONE" : request.getTriggerType().toUpperCase(Locale.ROOT));
        orderRecord.setTriggerPrice(request.getTriggerPrice());
        orderRecord.setStopLossPrice(request.getStopLossPrice());
        orderRecord.setTakeProfitPrice(request.getTakeProfitPrice());

        boolean marketOrder = "MARKET".equalsIgnoreCase(request.getType());
        if (marketOrder) {
            BigDecimal executePrice = marketDataService.getQuote(request.getTicker()).getPrice();
            TradeRequest tradeRequest = new TradeRequest();
            tradeRequest.setPortfolioId(request.getPortfolioId());
            tradeRequest.setTicker(request.getTicker());
            tradeRequest.setQuantity(request.getQuantity());
            tradeRequest.setPrice(executePrice);
            tradeRequest.setFee(BigDecimal.ZERO);
            if ("BUY".equalsIgnoreCase(request.getSide())) {
                transactionService.buy(tradeRequest);
            } else {
                transactionService.sell(tradeRequest);
            }
            orderRecord.setPrice(executePrice);
            orderRecord.setStatus("FILLED");
            attachProtectionOrdersIfNeeded(request.getPortfolioId(), asset.getTicker(), request.getQuantity(),
                    request.getStopLossPrice(), request.getTakeProfitPrice());
        } else {
            orderRecord.setStatus("PENDING");
        }

        orderRecord.setCreatedAt(LocalDateTime.now());
        orderRecord.setUpdatedAt(LocalDateTime.now());
        orderRecordMapper.insert(orderRecord);
        return OrderView.builder()
                .orderId(orderRecord.getId())
                .ticker(asset.getTicker())
                .type(orderRecord.getType())
                .side(orderRecord.getSide())
                .quantity(orderRecord.getQuantity())
                .price(orderRecord.getPrice())
                .triggerType(orderRecord.getTriggerType())
                .triggerPrice(orderRecord.getTriggerPrice())
                .stopLossPrice(orderRecord.getStopLossPrice())
                .takeProfitPrice(orderRecord.getTakeProfitPrice())
                .status(orderRecord.getStatus())
                .createdAt(orderRecord.getCreatedAt())
                .build();
    }

    @Override
    public PageResponse<OrderView> listOrders(OrderQuery query) {
        int page = Math.max(query.getPage(), 1);
        int pageSize = Math.max(query.getPageSize(), 1);
        int offset = (page - 1) * pageSize;
        long total = orderRecordMapper.countPage(query.getPortfolioId(), query.getStatus(), query.getSide(), query.getTicker());
        return PageResponse.<OrderView>builder()
                .records(orderRecordMapper.findPage(query.getPortfolioId(), query.getStatus(), query.getSide(), query.getTicker(), offset, pageSize).stream()
                .map(order -> {
                    Asset asset = assetMapper.findById(order.getAssetId());
                    return OrderView.builder()
                            .orderId(order.getId())
                            .ticker(asset.getTicker())
                            .type(order.getType())
                            .side(order.getSide())
                            .quantity(order.getQuantity())
                            .price(order.getPrice())
                            .triggerType(order.getTriggerType())
                            .triggerPrice(order.getTriggerPrice())
                            .stopLossPrice(order.getStopLossPrice())
                            .takeProfitPrice(order.getTakeProfitPrice())
                            .status(order.getStatus())
                            .createdAt(order.getCreatedAt())
                            .build();
                }).toList())
                .total(total)
                .page(page)
                .pageSize(pageSize)
                .build();
    }

    @Override
    @Transactional
    public OrderView cancelOrder(Long orderId) {
        OrderRecord order = orderRecordMapper.findById(orderId);
        if (order == null) {
            throw new BusinessException("Order not found");
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw new BusinessException("Only pending orders can be cancelled");
        }
        orderRecordMapper.updateStatus(orderId, "CANCELLED");
        Asset asset = assetMapper.findById(order.getAssetId());
        order.setStatus("CANCELLED");
        return OrderView.builder()
                .orderId(order.getId())
                .ticker(asset.getTicker())
                .type(order.getType())
                .side(order.getSide())
                .quantity(order.getQuantity())
                .price(order.getPrice())
                .triggerType(order.getTriggerType())
                .triggerPrice(order.getTriggerPrice())
                .stopLossPrice(order.getStopLossPrice())
                .takeProfitPrice(order.getTakeProfitPrice())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .build();
    }

    @Override
    @Transactional
    public List<OrderView> createProtectionOrders(CreateProtectionOrderRequest request) {
        return protectionOrderService.createProtectionOrdersForFilledBuy(
                request.getPortfolioId(),
                request.getTicker(),
                request.getQuantity(),
                request.getStopLossPrice(),
                request.getTakeProfitPrice()
        );
    }

    private void attachProtectionOrdersIfNeeded(Long portfolioId, String ticker, BigDecimal quantity,
                                                BigDecimal stopLossPrice, BigDecimal takeProfitPrice) {
        if (stopLossPrice == null && takeProfitPrice == null) {
            return;
        }
        protectionOrderService.createProtectionOrdersForFilledBuy(portfolioId, ticker, quantity, stopLossPrice, takeProfitPrice);
    }
}
