package com.wealthwave.portfolio.controller;

import com.wealthwave.portfolio.common.ApiResponse;
import com.wealthwave.portfolio.dto.PageResponse;
import com.wealthwave.portfolio.dto.TradeRequest;
import com.wealthwave.portfolio.dto.TradeResultView;
import com.wealthwave.portfolio.dto.TransactionQuery;
import com.wealthwave.portfolio.dto.TransactionOcrResultView;
import com.wealthwave.portfolio.dto.TransactionView;
import com.wealthwave.portfolio.dto.UpdateTransactionRequest;
import com.wealthwave.portfolio.service.TransactionOcrService;
import com.wealthwave.portfolio.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;
    private final TransactionOcrService transactionOcrService;

    @PostMapping("/buy")
    public ApiResponse<TradeResultView> buy(@Valid @RequestBody TradeRequest request) {
        return ApiResponse.success("Buy order executed", transactionService.buy(request));
    }

    @PostMapping("/sell")
    public ApiResponse<TradeResultView> sell(@Valid @RequestBody TradeRequest request) {
        return ApiResponse.success("Sell order executed", transactionService.sell(request));
    }

    @PostMapping("/ocr")
    public ApiResponse<TransactionOcrResultView> parseTradeImage(@RequestPart("file") MultipartFile file) {
        return ApiResponse.success("trade screenshot parsed", transactionOcrService.parseTradeImage(file));
    }

    @PatchMapping("/{transactionId}")
    public ApiResponse<TransactionView> updateTransaction(@PathVariable Long transactionId,
                                                          @Valid @RequestBody UpdateTransactionRequest request) {
        return ApiResponse.success("transaction updated", transactionService.updateTransaction(transactionId, request));
    }

    @GetMapping
    public ApiResponse<PageResponse<TransactionView>> list(@RequestParam Long portfolioId,
                                                           @RequestParam(required = false) String type,
                                                           @RequestParam(required = false) String ticker,
                                                           @RequestParam(defaultValue = "1") Integer page,
                                                           @RequestParam(defaultValue = "10") Integer pageSize) {
        TransactionQuery query = new TransactionQuery();
        query.setPortfolioId(portfolioId);
        query.setType(type);
        query.setTicker(ticker);
        query.setPage(page);
        query.setPageSize(pageSize);
        return ApiResponse.success("transaction records", transactionService.listTransactions(query));
    }
}
