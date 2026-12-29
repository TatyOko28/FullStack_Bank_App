package com.digitalbank.loan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.digitalbank.loan.service.LoanRepaymentService;
import com.digitalbank.support.AbstractIntegrationTest;

class LoanIT extends AbstractIntegrationTest {

    @Autowired
    private LoanRepaymentService repayments;
    @Autowired
    private JdbcClient jdbc;

    @Test
    void coversTheWholeLifeOfALoan() {
        TestCustomer alice = customer("100.00");
        String id = apply(alice);
        admin().post("/api/v1/admin/loans/" + id + "/approve").then().statusCode(200).body("installments", hasSize(6));
        assertThat(balance(alice)).isEqualByComparingTo("700");
        admin().post("/api/v1/admin/loans/" + id + "/approve").then().statusCode(422);

        for (int i = 0; i < 6; i++) {
            as(alice.token()).header("Idempotency-Key", key()).post("/api/v1/loans/" + id + "/repayments")
                    .then().statusCode(200);
        }

        as(alice.token()).get("/api/v1/loans/" + id).then().body("loan.status", equalTo("PAID_OFF"));
        assertThat(balance(alice)).isLessThan(new BigDecimal("100"));
        assertLedgerConsistent();
    }

    @Test
    void collectsDueInstallmentsOnceAndFlagsMissingFunds() {
        TestCustomer alice = customer("0");
        String id = apply(alice);
        admin().post("/api/v1/admin/loans/" + id + "/approve").then().statusCode(200);
        makeDue(id, 1);

        repayments.collectDue(UUID.fromString(id));
        BigDecimal afterFirst = balance(alice);
        repayments.collectDue(UUID.fromString(id));
        assertThat(afterFirst).isLessThan(new BigDecimal("600"));
        assertThat(balance(alice)).isEqualByComparingTo(afterFirst);

        admin().header("Idempotency-Key", key()).body(Map.of("iban", alice.iban(), "amount", afterFirst.toPlainString(),
                "description", "Retrait")).post("/api/v1/admin/cash/withdrawals").then().statusCode(201);
        makeDue(id, 2);
        repayments.collectDue(UUID.fromString(id));
        as(alice.token()).get("/api/v1/loans/" + id).then().body("installments[1].status", equalTo("OVERDUE"));
    }

    @Test
    void refusesTermsOutsideTheProduct() {
        TestCustomer alice = customer("0");
        as(alice.token()).body(Map.of("product", "PERSONAL", "amount", 80000, "termMonths", 48))
                .post("/api/v1/loans/simulations").then().statusCode(422).body("code", equalTo("LOAN_NOT_ELIGIBLE"));
        as(alice.token()).body(Map.of("product", "PERSONAL", "amount", 5000, "termMonths", 120))
                .post("/api/v1/loans/simulations").then().statusCode(422);
    }

    private String apply(TestCustomer customer) {
        return as(customer.token()).header("Idempotency-Key", key())
                .body(Map.of("accountId", customer.accountId(), "product", "PERSONAL", "amount", 600, "termMonths", 6,
                        "purpose", "Vélo"))
                .post("/api/v1/loans").then().statusCode(201).body("status", equalTo("PENDING")).extract().path("id");
    }

    private void makeDue(String loanId, int number) {
        jdbc.sql("UPDATE loan_installments SET due_date = CURRENT_DATE - 1 WHERE loan_id = :loan AND number = :number")
                .param("loan", UUID.fromString(loanId)).param("number", number).update();
    }
}
