package com.wealthwave.portfolio.mapper;

import com.wealthwave.portfolio.domain.Portfolio;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface PortfolioMapper {
    List<Portfolio> findAll();

    Portfolio findById(@Param("id") Long id);

    void insert(Portfolio portfolio);

    void updateCash(@Param("id") Long id, @Param("cash") BigDecimal cash);
}
