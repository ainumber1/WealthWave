package com.wealthwave.portfolio.domain;

import lombok.Data;

@Data
public class Asset {
    private Long id;
    private String ticker;
    private String name;
    private String assetType;
    private String market;
    private String currency;
}
