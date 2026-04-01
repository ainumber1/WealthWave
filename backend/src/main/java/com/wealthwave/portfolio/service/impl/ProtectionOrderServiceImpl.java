package com.wealthwave.portfolio.service.impl;

import com.wealthwave.portfolio.domain.Asset;
import com.wealthwave.portfolio.domain.OrderRecord;
import com.wealthwave.portfolio.dto.OrderView;
import com.wealthwave.portfolio.mapper.AssetMapper;
import com.wealthwave.portfolio.mapper.OrderRecordMapper;
import com.wealthwave.portfolio.service.AssetService;
import com.wealthwave.portfolio.service.ProtectionOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProtectionOrderServiceImpl implements ProtectionOrderService {

    private final OrderRecordMapper orderRecordMapper;
    private final AssetService assetService;
    private final AssetMapper assetMapper;

    @Override
    @Transactional
    public List<OrderView> createProtectionOrdersForFilledBuy(Long portfolioId, String ticker, BigDecimal quantity,
                                                              BigDecimal stopLossPrice, BigDecimal takeProfitPrice) {
        Asset asset = assetService.getOrCreateByTicker(ticker);
        List<OrderView> createdOrders = new ArrayList<>();
        if (stopLossPrice != null) {
            createdOrders.add(toView(insertProtectionOrder(portfolioId, asset.getId(), quantity, "STOP_LOSS", stopLossPrice)));
        }
        if (takeProfitPrice != null) {
            createdOrders.add(toView(insertProtectionOrder(portfolioId, asset.getId(), quantity, "TAKE_PROFIT", takeProfitPrice)));
        }
        return createdOrders;
    }

    private OrderRecord insertProtectionOrder(Long portfolioId, Long assetId, BigDecimal quantity,
                                              String triggerType, BigDecimal triggerPrice) {
        OrderRecord orderRecord = new OrderRecord();
        orderRecord.setPortfolioId(portfolioId);
        orderRecord.setAssetId(assetId);
        orderRecord.setType("MARKET");
        orderRecord.setSide("SELL");
        orderRecord.setQuantity(quantity);
        orderRecord.setPrice(triggerPrice);
        orderRecord.setStatus("PENDING");
        orderRecord.setTriggerType(triggerType);
        orderRecord.setTriggerPrice(triggerPrice);
        orderRecord.setStopLossPrice("STOP_LOSS".equals(triggerType) ? triggerPrice : null);
        orderRecord.setTakeProfitPrice("TAKE_PROFIT".equals(triggerType) ? triggerPrice : null);
        orderRecord.setCreatedAt(LocalDateTime.now());
        orderRecord.setUpdatedAt(LocalDateTime.now());
        orderRecordMapper.insert(orderRecord);
        return orderRecord;
    }

    private OrderView toView(OrderRecord order) {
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
    }
}
