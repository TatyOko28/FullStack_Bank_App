package com.digitalbank.loan.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.digitalbank.common.enums.Currency;
import com.digitalbank.loan.enums.LoanProduct;
import com.digitalbank.loan.enums.LoanStatus;

public record LoanResponse(UUID id, String reference, UUID accountId, LoanProduct product, BigDecimal principal,
                           Currency currency, BigDecimal annualRate, int termMonths, BigDecimal monthlyPayment,
                           BigDecimal outstandingPrincipal, LoanStatus status, String purpose, String rejectionReason,
                           Instant createdAt) {
}
