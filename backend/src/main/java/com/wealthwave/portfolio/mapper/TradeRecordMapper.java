package com.wealthwave.portfolio.mapper;

import com.wealthwave.portfolio.domain.TradeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TradeRecordMapper {
    void insert(TradeRecord tradeRecord);

    TradeRecord findById(@Param("id") Long id);

    void update(TradeRecord tradeRecord);

    List<TradeRecord> findPage(@Param("portfolioId") Long portfolioId,
                               @Param("type") String type,
                               @Param("ticker") String ticker,
                               @Param("offset") Integer offset,
                               @Param("pageSize") Integer pageSize);

    long countPage(@Param("portfolioId") Long portfolioId,
                   @Param("type") String type,
                   @Param("ticker") String ticker);
}
