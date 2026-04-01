package com.wealthwave.portfolio.mapper;

import com.wealthwave.portfolio.domain.Holding;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HoldingMapper {
    List<Holding> findByPortfolioId(@Param("portfolioId") Long portfolioId);

    Holding findByPortfolioIdAndAssetId(@Param("portfolioId") Long portfolioId, @Param("assetId") Long assetId);

    Holding findByPortfolioIdAndTicker(@Param("portfolioId") Long portfolioId, @Param("ticker") String ticker);

    List<Holding> findPage(@Param("portfolioId") Long portfolioId,
                           @Param("assetType") String assetType,
                           @Param("ticker") String ticker,
                           @Param("offset") Integer offset,
                           @Param("pageSize") Integer pageSize);

    long countPage(@Param("portfolioId") Long portfolioId,
                   @Param("assetType") String assetType,
                   @Param("ticker") String ticker);

    void insert(Holding holding);

    void update(Holding holding);

    void deleteById(@Param("id") Long id);
}
