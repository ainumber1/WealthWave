package com.wealthwave.portfolio.service;

import com.wealthwave.portfolio.dto.CreateOrderRequest;
import com.wealthwave.portfolio.dto.CreateProtectionOrderRequest;
import com.wealthwave.portfolio.dto.OrderQuery;
import com.wealthwave.portfolio.dto.OrderView;
import com.wealthwave.portfolio.dto.PageResponse;

import java.util.List;

public interface OrderService {
    OrderView createOrder(CreateOrderRequest request);

    PageResponse<OrderView> listOrders(OrderQuery query);

    OrderView cancelOrder(Long orderId);

    List<OrderView> createProtectionOrders(CreateProtectionOrderRequest request);
}
