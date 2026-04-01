package com.wealthwave.portfolio.dto;

import lombok.Data;

@Data
public class HoldingQuery {
    private Long portfolioId;
    private String assetType;
    private String ticker;
    private Integer page = 1;
    private Integer pageSize = 10;
}
