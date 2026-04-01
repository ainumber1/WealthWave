package com.wealthwave.portfolio.mapper;

import com.wealthwave.portfolio.domain.OrderRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderRecordMapper {
    void insert(OrderRecord orderRecord);

    List<OrderRecord> findPage(@Param("portfolioId") Long portfolioId,
                               @Param("status") String status,
                               @Param("side") String side,
                               @Param("ticker") String ticker,
                               @Param("offset") Integer offset,
                               @Param("pageSize") Integer pageSize);

    long countPage(@Param("portfolioId") Long portfolioId,
                   @Param("status") String status,
                   @Param("side") String side,
                   @Param("ticker") String ticker);

    OrderRecord findById(@Param("id") Long id);

    void updateStatus(@Param("id") Long id, @Param("status") String status);
}
