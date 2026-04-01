package com.wealthwave.portfolio.service;

import com.wealthwave.portfolio.domain.Asset;

public interface AssetService {
    Asset getOrCreateByTicker(String ticker);
}
