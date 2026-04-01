package com.wealthwave.portfolio.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Portfolio {
    private Long id;
    private String name;
    private String description;
    private BigDecimal cash;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
