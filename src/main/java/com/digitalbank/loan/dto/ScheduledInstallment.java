package com.digitalbank.loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ScheduledInstallment(int number, LocalDate dueDate, BigDecimal principal, BigDecimal interest,
                                   BigDecimal remainingPrincipal) {

    public BigDecimal total() {
        return principal.add(interest);
    }
}
