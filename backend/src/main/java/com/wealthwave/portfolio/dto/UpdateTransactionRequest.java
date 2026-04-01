package com.wealthwave.portfolio.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UpdateTransactionRequest {
    @NotBlank(message = "must not be blank")
    private String ticker;

    @NotBlank(message = "must not be blank")
    private String type;

    @NotNull(message = "is required")
    @DecimalMin(value = "0.0001", message = "must be greater than 0")
    private BigDecimal quantity;

    @NotNull(message = "is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "must be greater than 0")
    private BigDecimal price;

    @DecimalMin(value = "0.0", inclusive = true, message = "must be greater than or equal to 0")
    private BigDecimal fee;

    @NotNull(message = "is required")
    private LocalDateTime tradeTime;
}
