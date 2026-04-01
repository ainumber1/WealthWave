package com.wealthwave.portfolio.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PageResponse<T> {
    private List<T> records;
    private long total;
    private int page;
    private int pageSize;
}
