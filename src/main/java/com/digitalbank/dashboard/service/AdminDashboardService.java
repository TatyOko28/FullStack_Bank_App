package com.digitalbank.dashboard.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.dashboard.dto.AdminDashboardResponse;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final JdbcClient jdbc;
    private final Clock clock;

    @Transactional(readOnly = true)
    public AdminDashboardResponse get() {
        return new AdminDashboardResponse(
                count("SELECT count(*) FROM customers"),
                count("SELECT count(*) FROM customers WHERE kyc_status = 'PENDING'"),
                count("SELECT count(*) FROM accounts WHERE status <> 'CLOSED'"),
                count("SELECT count(*) FROM loans WHERE status = 'PENDING'"),
                count("SELECT count(*) FROM fraud_cases WHERE status = 'OPEN'"),
                count("SELECT count(*) FROM loan_installments WHERE status = 'OVERDUE'"),
                totals("SELECT currency, SUM(balance) AS amount FROM accounts GROUP BY currency ORDER BY currency"),
                totals("SELECT currency, SUM(outstanding_principal) AS amount FROM loans WHERE status = 'ACTIVE' "
                        + "GROUP BY currency ORDER BY currency"),
                dailyVolumes());
    }

    private List<AdminDashboardResponse.DailyVolume> dailyVolumes() {
        LocalDate today = LocalDate.now(clock);
        return jdbc.sql("""
                SELECT d.day::date AS day, count(t.id) AS total
                FROM generate_series(CAST(:from AS date), CAST(:to AS date), INTERVAL '1 day') AS d (day)
                LEFT JOIN bank_transactions t ON t.status = 'COMPLETED'
                     AND t.completed_at >= d.day AT TIME ZONE 'UTC'
                     AND t.completed_at < (d.day + INTERVAL '1 day') AT TIME ZONE 'UTC'
                GROUP BY d.day ORDER BY d.day""")
                .param("from", today.minusDays(13)).param("to", today)
                .query((rs, row) -> new AdminDashboardResponse.DailyVolume(rs.getObject("day", LocalDate.class),
                        rs.getLong("total"))).list();
    }

    private long count(String sql) {
        return jdbc.sql(sql).query(Long.class).single();
    }

    private List<AdminDashboardResponse.CurrencyTotal> totals(String sql) {
        return jdbc.sql(sql).query((rs, row) -> new AdminDashboardResponse.CurrencyTotal(rs.getString("currency"),
                rs.getBigDecimal("amount"))).list();
    }
}
