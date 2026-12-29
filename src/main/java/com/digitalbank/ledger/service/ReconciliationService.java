package com.digitalbank.ledger.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.ledger.dto.ReconciliationReport;
import com.digitalbank.ledger.dto.TrialBalanceLine;
import com.digitalbank.ledger.enums.LedgerAccountType;

/** Compare les soldes affichés aux clients avec ceux recalculés depuis le journal. */
@Slf4j
@Service
public class ReconciliationService {

    private final JdbcClient jdbc;
    private final Clock clock;
    private final AtomicLong mismatchGauge;

    public ReconciliationService(JdbcClient jdbc, Clock clock, MeterRegistry metrics) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.mismatchGauge = metrics.gauge("bank.ledger.mismatches", new AtomicLong());
    }

    @Transactional(readOnly = true)
    public List<TrialBalanceLine> trialBalance() {
        // Les comptes clients sont regroupés : la balance reste lisible quel que soit leur nombre.
        return jdbc.sql("""
                SELECT CASE WHEN la.account_id IS NULL THEN la.code ELSE 'CUSTOMER_DEPOSITS-' || la.currency END AS code,
                       CASE WHEN la.account_id IS NULL THEN la.name ELSE 'Depots de la clientele ' || la.currency END AS name,
                       la.type, la.currency,
                       COALESCE(SUM(l.amount) FILTER (WHERE l.direction = 'DEBIT'), 0)  AS debit,
                       COALESCE(SUM(l.amount) FILTER (WHERE l.direction = 'CREDIT'), 0) AS credit
                FROM ledger_accounts la LEFT JOIN journal_lines l ON l.ledger_account_id = la.id
                GROUP BY 1, 2, 3, 4 ORDER BY 4, 1""")
                .query((rs, row) -> {
                    LedgerAccountType type = LedgerAccountType.valueOf(rs.getString("type"));
                    BigDecimal debit = rs.getBigDecimal("debit");
                    BigDecimal credit = rs.getBigDecimal("credit");
                    return new TrialBalanceLine(rs.getString("code"), rs.getString("name"), type,
                            rs.getString("currency"), debit, credit,
                            type.isDebitNormal() ? debit.subtract(credit) : credit.subtract(debit));
                }).list();
    }

    @Transactional(readOnly = true)
    public ReconciliationReport reconcile() {
        List<ReconciliationReport.Mismatch> mismatches = jdbc.sql("""
                SELECT a.iban, a.balance,
                       COALESCE(SUM(CASE l.direction WHEN 'CREDIT' THEN l.amount WHEN 'DEBIT' THEN -l.amount END), 0) AS ledger
                FROM accounts a
                LEFT JOIN ledger_accounts la ON la.account_id = a.id
                LEFT JOIN journal_lines l ON l.ledger_account_id = la.id
                GROUP BY a.id
                HAVING a.balance <> COALESCE(SUM(CASE l.direction WHEN 'CREDIT' THEN l.amount WHEN 'DEBIT' THEN -l.amount END), 0)""")
                .query((rs, row) -> new ReconciliationReport.Mismatch(rs.getString("iban"),
                        rs.getBigDecimal("balance"), rs.getBigDecimal("ledger"))).list();
        List<UUID> unbalanced = jdbc.sql("""
                SELECT journal_entry_id FROM journal_lines GROUP BY journal_entry_id
                HAVING SUM(CASE direction WHEN 'DEBIT' THEN amount ELSE -amount END) <> 0""")
                .query(UUID.class).list();
        mismatchGauge.set(mismatches.size() + unbalanced.size());
        return new ReconciliationReport(clock.instant(), mismatches.isEmpty() && unbalanced.isEmpty(), mismatches,
                unbalanced);
    }

    @Scheduled(cron = "0 0 2 * * *")
    public void nightly() {
        ReconciliationReport report = reconcile();
        if (!report.consistent()) {
            log.error("Rapprochement comptable en échec : {}", report);
        }
    }
}
