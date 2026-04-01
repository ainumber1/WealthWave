package com.wealthwave.portfolio.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreatePortfolioRequest {
    @NotBlank(message = "must not be blank")
    private String name;
    private String description;
    @DecimalMin(value = "0.0", inclusive = true, message = "must be greater than or equal to 0")
    private BigDecimal cash;
}
