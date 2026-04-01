package com.wealthwave.portfolio.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "app.market-data")
public class MarketDataProperties {

    private String baseUrl = "https://c4rm9elh30.execute-api.us-east-1.amazonaws.com/default/cachedPriceData";
    private Map<String, BigDecimal> fallbackPrices = new LinkedHashMap<>();
}
