package com.wealthwave.portfolio.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class AllocationView {
    private String assetType;
    private BigDecimal value;
    private BigDecimal ratio;
}
