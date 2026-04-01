package com.wealthwave.portfolio.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateOrderRequest {
    @NotNull(message = "is required")
    private Long portfolioId;
    @NotBlank(message = "must not be blank")
    private String ticker;
    @NotBlank(message = "must not be blank")
    private String type;
    @NotBlank(message = "must not be blank")
    private String side;
    @DecimalMin(value = "0.0001", message = "must be greater than 0")
    private BigDecimal quantity;
    @DecimalMin(value = "0.0", inclusive = false, message = "must be greater than 0")
    private BigDecimal price;
    private String triggerType;
    @DecimalMin(value = "0.0", inclusive = false, message = "must be greater than 0")
    private BigDecimal triggerPrice;
    @DecimalMin(value = "0.0", inclusive = false, message = "must be greater than 0")
    private BigDecimal stopLossPrice;
    @DecimalMin(value = "0.0", inclusive = false, message = "must be greater than 0")
    private BigDecimal takeProfitPrice;
}
