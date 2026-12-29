package com.digitalbank.loan.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import com.digitalbank.loan.enums.LoanProduct;

public record LoanSimulationRequest(@NotNull LoanProduct product,
                                    @NotNull @Digits(integer = 9, fraction = 2) @DecimalMin("1") BigDecimal amount,
                                    @Min(6) @Max(300) int termMonths) {
}
