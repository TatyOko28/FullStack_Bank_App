package com.digitalbank.loan.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.digitalbank.loan.enums.InstallmentStatus;

public record InstallmentResponse(int number, LocalDate dueDate, BigDecimal principal, BigDecimal interest,
                                  BigDecimal total, InstallmentStatus status, Instant paidAt) {
}
