package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransactionView {
    private Long id;
    private String type;
    private String ticker;
    private String assetName;
    private BigDecimal quantity;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal realizedProfit;
    private LocalDateTime tradeTime;
}
