package com.wealthwave.portfolio.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class PerformancePointView {
    private String label;
    private BigDecimal value;
}
