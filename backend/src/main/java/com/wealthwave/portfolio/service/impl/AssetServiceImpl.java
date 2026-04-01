package com.wealthwave.portfolio.service.impl;

import com.wealthwave.portfolio.domain.Asset;
import com.wealthwave.portfolio.mapper.AssetMapper;
import com.wealthwave.portfolio.service.AssetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AssetServiceImpl implements AssetService {

    private final AssetMapper assetMapper;

    @Override
    public Asset getOrCreateByTicker(String ticker) {
        String normalized = ticker.toUpperCase(Locale.ROOT);
        Asset asset = assetMapper.findByTicker(normalized);
        if (asset != null) {
            return asset;
        }
        Asset created = new Asset();
        created.setTicker(normalized);
        created.setName(normalized + " Holdings");
        created.setAssetType("STOCK");
        created.setMarket("NASDAQ");
        created.setCurrency("USD");
        assetMapper.insert(created);
        return created;
    }
}
