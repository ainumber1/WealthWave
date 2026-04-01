package com.wealthwave.portfolio.mapper;

import com.wealthwave.portfolio.domain.Asset;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AssetMapper {
    Asset findByTicker(@Param("ticker") String ticker);

    Asset findById(@Param("id") Long id);

    void insert(Asset asset);
}
