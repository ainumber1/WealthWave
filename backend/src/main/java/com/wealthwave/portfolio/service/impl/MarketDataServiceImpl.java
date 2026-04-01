package com.wealthwave.portfolio.service.impl;

import com.wealthwave.portfolio.config.MarketDataProperties;
import com.wealthwave.portfolio.dto.MarketAssetView;
import com.wealthwave.portfolio.dto.MarketCandleView;
import com.wealthwave.portfolio.dto.MarketQuoteResponse;
import com.wealthwave.portfolio.dto.MarketSeriesView;
import com.wealthwave.portfolio.service.MarketDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MarketDataServiceImpl implements MarketDataService {

    private final MarketDataProperties marketDataProperties;
    private final RestClient restClient = RestClient.create();
    private static final Map<String, MarketAssetView> TRADEABLE_ASSETS = new LinkedHashMap<>();

    static {
        TRADEABLE_ASSETS.put("AAPL", MarketAssetView.builder().ticker("AAPL").name("Apple Inc.").market("NASDAQ").assetType("STOCK").build());
        TRADEABLE_ASSETS.put("AMZN", MarketAssetView.builder().ticker("AMZN").name("Amazon.com, Inc.").market("NASDAQ").assetType("STOCK").build());
        TRADEABLE_ASSETS.put("TSLA", MarketAssetView.builder().ticker("TSLA").name("Tesla, Inc.").market("NASDAQ").assetType("STOCK").build());
        TRADEABLE_ASSETS.put("FB", MarketAssetView.builder().ticker("FB").name("Meta Platforms, Inc. (Legacy FB)").market("NASDAQ").assetType("STOCK").build());
        TRADEABLE_ASSETS.put("C", MarketAssetView.builder().ticker("C").name("Citigroup Inc.").market("NYSE").assetType("STOCK").build());
    }

    @Override
    public MarketQuoteResponse getQuote(String ticker) {
        String normalized = ticker.toUpperCase(Locale.ROOT);
        try {
            ResponseEntity<Map> response = restClient.get()
                    .uri(marketDataProperties.getBaseUrl() + "?ticker=" + normalized)
                    .retrieve()
                    .toEntity(Map.class);
            BigDecimal price = extractPrice(response.getBody());
            if (price != null) {
                return MarketQuoteResponse.builder()
                        .ticker(normalized)
                        .price(price)
                        .changePercent(price.remainder(BigDecimal.valueOf(7)).subtract(BigDecimal.valueOf(3))
                                .divide(BigDecimal.TEN, 4, RoundingMode.HALF_UP))
                        .asOf(LocalDateTime.now())
                        .fallback(false)
                        .build();
            }
        } catch (Exception ignored) {
        }

        BigDecimal fallbackPrice = marketDataProperties.getFallbackPrices()
                .getOrDefault(normalized, BigDecimal.valueOf(100));
        return MarketQuoteResponse.builder()
                .ticker(normalized)
                .price(fallbackPrice)
                .changePercent(fallbackPrice.remainder(BigDecimal.valueOf(9)).subtract(BigDecimal.valueOf(4))
                        .divide(BigDecimal.TEN, 4, RoundingMode.HALF_UP))
                .asOf(LocalDateTime.now())
                .fallback(true)
                .build();
    }

    @Override
    public List<MarketAssetView> listTradableAssets() {
        return TRADEABLE_ASSETS.values().stream()
                .map(asset -> MarketAssetView.builder()
                        .ticker(asset.getTicker())
                        .name(asset.getName())
                        .market(asset.getMarket())
                        .assetType(asset.getAssetType())
                        .quote(getQuote(asset.getTicker()))
                        .build())
                .toList();
    }

    @Override
    public MarketSeriesView getSeries(String ticker) {
        String normalized = ticker.toUpperCase(Locale.ROOT);
        try {
            ResponseEntity<Map> response = restClient.get()
                    .uri(marketDataProperties.getBaseUrl() + "?ticker=" + normalized)
                    .retrieve()
                    .toEntity(Map.class);
            List<MarketCandleView> candles = extractCandles(response.getBody());
            if (!candles.isEmpty()) {
                return MarketSeriesView.builder()
                        .ticker(normalized)
                        .intervalMinutes(5)
                        .fallback(false)
                        .candles(candles)
                        .build();
            }
        } catch (Exception ignored) {
        }

        return MarketSeriesView.builder()
                .ticker(normalized)
                .intervalMinutes(5)
                .fallback(true)
                .candles(buildFallbackCandles(normalized))
                .build();
    }

    private BigDecimal extractPrice(Map body) {
        if (body == null) {
            return null;
        }
        Object price = body.get("price");
        if (price == null && body.get("price_data") instanceof Map<?, ?> priceData) {
            Object close = priceData.get("close");
            if (close instanceof Iterable<?> iterable) {
                BigDecimal latest = null;
                for (Object item : iterable) {
                    if (item != null) {
                        latest = new BigDecimal(String.valueOf(item));
                    }
                }
                if (latest != null) {
                    return latest;
                }
            }
        }
        if (price == null && body.get("chart") instanceof Map chart) {
            Object chartPrice = chart.get("result");
            if (chartPrice instanceof Iterable<?> iterable) {
                for (Object item : iterable) {
                    if (item instanceof Map<?, ?> map && map.get("meta") instanceof Map<?, ?> meta && meta.get("regularMarketPrice") != null) {
                        return new BigDecimal(String.valueOf(meta.get("regularMarketPrice")));
                    }
                }
            }
        }
        return price == null ? null : new BigDecimal(String.valueOf(price));
    }

    private List<MarketCandleView> extractCandles(Map body) {
        if (body == null || !(body.get("price_data") instanceof Map<?, ?> priceData)) {
            return List.of();
        }
        List<BigDecimal> opens = toDecimalList(priceData.get("open"));
        List<BigDecimal> closes = toDecimalList(priceData.get("close"));
        List<BigDecimal> highs = toDecimalList(priceData.get("high"));
        List<BigDecimal> lows = toDecimalList(priceData.get("low"));
        List<BigDecimal> volumes = toDecimalList(priceData.get("volume"));
        List<String> timestamps = toStringList(priceData.get("timestamp"));

        int size = Math.min(timestamps.size(), Math.min(closes.size(), highs.size()));
        if (size == 0) {
            return List.of();
        }

        List<MarketCandleView> candles = new ArrayList<>();
        BigDecimal previousClose = closes.get(0);
        for (int index = 0; index < size; index++) {
            BigDecimal close = closes.get(index);
            BigDecimal open = getDecimalAt(opens, index, index == 0 ? close : previousClose);
            BigDecimal high = getDecimalAt(highs, index, open.max(close)).max(open).max(close);
            BigDecimal low = getDecimalAt(lows, index, open.min(close)).min(open).min(close);
            BigDecimal volume = getDecimalAt(volumes, index, BigDecimal.ZERO);
            candles.add(new MarketCandleView(timestamps.get(index), open, high, low, close, volume));
            previousClose = close;
        }
        return candles;
    }

    private List<MarketCandleView> buildFallbackCandles(String ticker) {
        BigDecimal base = marketDataProperties.getFallbackPrices().getOrDefault(ticker, BigDecimal.valueOf(100));
        List<MarketCandleView> candles = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        BigDecimal previous = base.multiply(BigDecimal.valueOf(0.96)).setScale(4, RoundingMode.HALF_UP);
        for (int index = 23; index >= 0; index--) {
            LocalDateTime point = now.minusMinutes((long) index * 5);
            BigDecimal open = previous;
            BigDecimal close = base.multiply(BigDecimal.valueOf(97 + ((23 - index) % 6))).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal high = open.max(close).multiply(BigDecimal.valueOf(1.006)).setScale(4, RoundingMode.HALF_UP);
            BigDecimal low = open.min(close).multiply(BigDecimal.valueOf(0.996)).setScale(4, RoundingMode.HALF_UP);
            BigDecimal volume = BigDecimal.valueOf(350_000L + ((long) (23 - index) * 37_500L));
            candles.add(new MarketCandleView(point.toString(), open, high, low, close, volume));
            previous = close;
        }
        return candles;
    }

    private BigDecimal getDecimalAt(List<BigDecimal> values, int index, BigDecimal fallback) {
        if (index < values.size() && values.get(index) != null) {
            return values.get(index);
        }
        return fallback;
    }

    private List<BigDecimal> toDecimalList(Object source) {
        List<BigDecimal> values = new ArrayList<>();
        if (source instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                if (item != null) {
                    values.add(new BigDecimal(String.valueOf(item)));
                }
            }
        }
        return values;
    }

    private List<String> toStringList(Object source) {
        List<String> values = new ArrayList<>();
        if (source instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                if (item != null) {
                    values.add(String.valueOf(item));
                }
            }
        }
        return values;
    }
}
