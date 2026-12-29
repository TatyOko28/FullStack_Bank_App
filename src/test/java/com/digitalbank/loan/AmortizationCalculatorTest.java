package com.digitalbank.loan;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.digitalbank.loan.dto.ScheduledInstallment;
import com.digitalbank.loan.service.AmortizationCalculator;

class AmortizationCalculatorTest {

    private final AmortizationCalculator calculator = new AmortizationCalculator();

    @Test
    void computesTheUsualAnnuity() {
        // Valeur de référence : 10 000 sur 12 mois à 12 % = 888,49 par mois
        assertThat(calculator.monthlyPayment(new BigDecimal("10000"), new BigDecimal("12"), 12))
                .isEqualByComparingTo("888.49");
    }

    @ParameterizedTest
    @CsvSource({"10000,6.5,48", "250000,3.4,300", "500,4.2,6", "9999.99,0,7", "75000,6.5,84"})
    void repaysExactlyThePrincipal(BigDecimal principal, BigDecimal rate, int months) {
        List<ScheduledInstallment> schedule = calculator.schedule(principal, rate, months, LocalDate.of(2026, 1, 31));

        assertThat(schedule).hasSize(months);
        assertThat(schedule.stream().map(ScheduledInstallment::principal).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(principal);
        assertThat(schedule.getLast().remainingPrincipal()).isEqualByComparingTo("0");
        assertThat(schedule).allSatisfy(line -> assertThat(line.principal()).isPositive());
    }

    @Test
    void keepsDueDatesAtTheEndOfTheMonth() {
        List<ScheduledInstallment> schedule = calculator.schedule(new BigDecimal("600"), BigDecimal.ZERO, 6,
                LocalDate.of(2026, 1, 31));

        assertThat(schedule.get(0).dueDate()).isEqualTo(LocalDate.of(2026, 2, 28));
        assertThat(schedule.get(1).dueDate()).isEqualTo(LocalDate.of(2026, 3, 31));
    }
}
