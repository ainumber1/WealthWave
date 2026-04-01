package com.wealthwave.portfolio.controller;

import com.wealthwave.portfolio.common.ApiResponse;
import com.wealthwave.portfolio.dto.CreateOrderRequest;
import com.wealthwave.portfolio.dto.CreateProtectionOrderRequest;
import com.wealthwave.portfolio.dto.OrderQuery;
import com.wealthwave.portfolio.dto.OrderView;
import com.wealthwave.portfolio.dto.PageResponse;
import com.wealthwave.portfolio.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ApiResponse<OrderView> create(@Valid @RequestBody CreateOrderRequest request) {
        return ApiResponse.success("Order created", orderService.createOrder(request));
    }

    @PostMapping("/protection")
    public ApiResponse<List<OrderView>> createProtection(@Valid @RequestBody CreateProtectionOrderRequest request) {
        return ApiResponse.success("Protection orders created", orderService.createProtectionOrders(request));
    }

    @GetMapping
    public ApiResponse<PageResponse<OrderView>> list(@RequestParam Long portfolioId,
                                                     @RequestParam(required = false) String status,
                                                     @RequestParam(required = false) String side,
                                                     @RequestParam(required = false) String ticker,
                                                     @RequestParam(defaultValue = "1") Integer page,
                                                     @RequestParam(defaultValue = "10") Integer pageSize) {
        OrderQuery query = new OrderQuery();
        query.setPortfolioId(portfolioId);
        query.setStatus(status);
        query.setSide(side);
        query.setTicker(ticker);
        query.setPage(page);
        query.setPageSize(pageSize);
        return ApiResponse.success("order records", orderService.listOrders(query));
    }

    @PatchMapping("/{orderId}/cancel")
    public ApiResponse<OrderView> cancel(@PathVariable Long orderId) {
        return ApiResponse.success("Order cancelled", orderService.cancelOrder(orderId));
    }
}
