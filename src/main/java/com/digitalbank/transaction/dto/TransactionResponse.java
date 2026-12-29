package com.digitalbank.transaction.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.digitalbank.common.enums.Currency;
import com.digitalbank.transaction.enums.TransactionStatus;
import com.digitalbank.transaction.enums.TransactionType;

public record TransactionResponse(UUID id, String reference, TransactionType type, TransactionStatus status,
                                  String sourceIban, String destinationIban, BigDecimal amount, Currency currency,
                                  String description, String failureReason, Instant createdAt, Instant completedAt) {
}
