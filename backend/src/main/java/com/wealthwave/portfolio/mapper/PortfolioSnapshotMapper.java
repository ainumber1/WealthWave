package com.wealthwave.portfolio.mapper;

import com.wealthwave.portfolio.domain.PortfolioSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface PortfolioSnapshotMapper {
    void upsert(PortfolioSnapshot snapshot);

    List<PortfolioSnapshot> findRecentByPortfolioId(@Param("portfolioId") Long portfolioId, @Param("limit") Integer limit);

    PortfolioSnapshot findByPortfolioIdAndDate(@Param("portfolioId") Long portfolioId, @Param("snapshotDate") LocalDate snapshotDate);
}
