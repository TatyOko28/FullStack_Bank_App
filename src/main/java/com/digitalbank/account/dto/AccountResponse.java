package com.digitalbank.account.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.digitalbank.account.enums.AccountStatus;
import com.digitalbank.account.enums.AccountType;
import com.digitalbank.common.enums.Currency;

public record AccountResponse(UUID id, String iban, AccountType type, Currency currency, AccountStatus status,
                              BigDecimal balance, BigDecimal available, Instant createdAt) {
}
