package com.digitalbank.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AdminDashboardResponse(long customers, long pendingKyc, long openAccounts, long pendingLoans,
                                     long openFraudCases, long overdueInstallments, List<CurrencyTotal> deposits,
                                     List<CurrencyTotal> outstandingLoans, List<DailyVolume> dailyVolumes) {

    public record CurrencyTotal(String currency, BigDecimal amount) {
    }

    /** Nombre d'opérations exécutées par jour (UTC) sur 14 jours, jours vides compris. */
    public record DailyVolume(LocalDate day, long count) {
    }
}
