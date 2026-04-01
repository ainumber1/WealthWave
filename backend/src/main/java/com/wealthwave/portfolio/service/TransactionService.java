package com.wealthwave.portfolio.service;

import com.wealthwave.portfolio.dto.PageResponse;
import com.wealthwave.portfolio.dto.TradeRequest;
import com.wealthwave.portfolio.dto.TradeResultView;
import com.wealthwave.portfolio.dto.TransactionQuery;
import com.wealthwave.portfolio.dto.TransactionView;
import com.wealthwave.portfolio.dto.UpdateTransactionRequest;

public interface TransactionService {
    TradeResultView buy(TradeRequest request);

    TradeResultView sell(TradeRequest request);

    PageResponse<TransactionView> listTransactions(TransactionQuery query);

    TransactionView updateTransaction(Long transactionId, UpdateTransactionRequest request);
}
