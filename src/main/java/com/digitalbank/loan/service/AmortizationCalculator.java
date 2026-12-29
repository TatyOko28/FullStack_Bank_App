package com.digitalbank.loan.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.digitalbank.loan.dto.ScheduledInstallment;

/** Échéancier à mensualités constantes ; la dernière échéance absorbe les arrondis. */
@Component
public class AmortizationCalculator {

    private static final int PRECISION = 12;

    public BigDecimal monthlyPayment(BigDecimal principal, BigDecimal annualRate, int months) {
        BigDecimal rate = monthlyRate(annualRate);
        if (rate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        // M = P * r * (1+r)^n / ((1+r)^n - 1)
        BigDecimal growth = BigDecimal.ONE.add(rate).pow(months);
        return principal.multiply(rate).multiply(growth)
                .divide(growth.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
    }

    public List<ScheduledInstallment> schedule(BigDecimal principal, BigDecimal annualRate, int months, LocalDate start) {
        BigDecimal rate = monthlyRate(annualRate);
        BigDecimal payment = monthlyPayment(principal, annualRate, months);
        BigDecimal remaining = principal.setScale(2, RoundingMode.UNNECESSARY);
        List<ScheduledInstallment> schedule = new ArrayList<>(months);
        for (int number = 1; number <= months; number++) {
            BigDecimal interest = remaining.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            BigDecimal capital = number == months ? remaining : payment.subtract(interest).min(remaining);
            remaining = remaining.subtract(capital);
            schedule.add(new ScheduledInstallment(number, start.plusMonths(number), capital, interest, remaining));
        }
        return schedule;
    }

    private static BigDecimal monthlyRate(BigDecimal annualRate) {
        return annualRate.divide(BigDecimal.valueOf(1200), PRECISION, RoundingMode.HALF_UP);
    }
}
