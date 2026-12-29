package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotNull;

import com.digitalbank.account.enums.AccountType;
import com.digitalbank.common.enums.Currency;

public record OpenAccountRequest(@NotNull AccountType type, @NotNull Currency currency) {
}
