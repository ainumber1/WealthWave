package com.wealthwave.portfolio.service;

import com.wealthwave.portfolio.dto.TransactionOcrResultView;
import org.springframework.web.multipart.MultipartFile;

public interface TransactionOcrService {
    TransactionOcrResultView parseTradeImage(MultipartFile file);
}
