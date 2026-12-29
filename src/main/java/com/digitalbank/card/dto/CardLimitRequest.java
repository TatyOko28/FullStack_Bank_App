package com.digitalbank.card.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record CardLimitRequest(@NotNull @DecimalMin("1") @Digits(integer = 9, fraction = 2) BigDecimal dailyLimit) {
}
