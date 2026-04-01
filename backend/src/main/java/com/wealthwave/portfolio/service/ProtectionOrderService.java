package com.wealthwave.portfolio.service;

import com.wealthwave.portfolio.dto.OrderView;

import java.math.BigDecimal;
import java.util.List;

public interface ProtectionOrderService {
    List<OrderView> createProtectionOrdersForFilledBuy(Long portfolioId, String ticker, BigDecimal quantity,
                                                       BigDecimal stopLossPrice, BigDecimal takeProfitPrice);
}
