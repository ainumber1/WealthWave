package com.wealthwave.portfolio.dto;

import lombok.Data;

@Data
public class OrderQuery {
    private Long portfolioId;
    private String status;
    private String side;
    private String ticker;
    private Integer page = 1;
    private Integer pageSize = 10;
}
