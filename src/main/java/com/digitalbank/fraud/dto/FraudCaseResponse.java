package com.digitalbank.fraud.dto;

import java.time.Instant;
import java.util.UUID;

import com.digitalbank.fraud.enums.FraudCaseStatus;
import com.digitalbank.transaction.dto.TransactionResponse;

public record FraudCaseResponse(UUID id, int score, String reasons, FraudCaseStatus status, String comment,
                                Instant createdAt, Instant reviewedAt, TransactionResponse transaction) {
}
