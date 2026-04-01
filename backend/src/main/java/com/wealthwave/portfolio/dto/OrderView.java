package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderView {
    private Long orderId;
    private String ticker;
    private String type;
    private String side;
    private BigDecimal quantity;
    private BigDecimal price;
    private String triggerType;
    private BigDecimal triggerPrice;
    private BigDecimal stopLossPrice;
    private BigDecimal takeProfitPrice;
    private String status;
    private LocalDateTime createdAt;
}
