package com.digitalbank.loan.dto;

import java.math.BigDecimal;
import java.util.List;

public record LoanSimulationResponse(BigDecimal annualRate, BigDecimal monthlyPayment, BigDecimal totalInterest,
                                     BigDecimal totalCost, List<ScheduledInstallment> schedule) {
}
