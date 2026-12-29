package com.digitalbank.card.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CardPaymentRequest(@NotNull @DecimalMin("0.01") @Digits(integer = 9, fraction = 2) BigDecimal amount,
                                 @NotBlank @Size(max = 200) String merchant) {
}
