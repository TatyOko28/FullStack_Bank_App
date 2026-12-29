package com.digitalbank.loan.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.digitalbank.loan.enums.LoanProduct;

public record LoanApplicationRequest(@NotNull UUID accountId, @NotNull LoanProduct product,
                                     @NotNull @Digits(integer = 9, fraction = 2) @DecimalMin("1") BigDecimal amount,
                                     @Min(6) @Max(300) int termMonths, @NotBlank @Size(max = 200) String purpose) {
}
