package com.digitalbank.ledger;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import com.digitalbank.support.AbstractIntegrationTest;

/** Les garde-fous de la base tiennent même si le code applicatif se trompe. */
class LedgerDatabaseIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private TransactionTemplate tx;

    @Test
    void theDatabaseRefusesUnbalancedEntriesAndChanges() {
        customer("10.00");
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            UUID entry = UUID.randomUUID();
            jdbc.sql("INSERT INTO journal_entries VALUES (:id, :ref, 'test', 'EUR', now())")
                    .param("id", entry).param("ref", "T-" + entry.toString().substring(0, 20)).update();
            jdbc.sql("""
                    INSERT INTO journal_lines SELECT gen_random_uuid(), :entry, id, 'DEBIT', 10, now()
                    FROM ledger_accounts WHERE code = 'CASH-EUR'""").param("entry", entry).update();
        })).hasStackTraceContaining("desequilibree");
        assertThatThrownBy(() -> jdbc.sql("DELETE FROM journal_lines").update()).hasStackTraceContaining("immuable");
        assertThatThrownBy(() -> jdbc.sql("UPDATE accounts SET balance = -1").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
