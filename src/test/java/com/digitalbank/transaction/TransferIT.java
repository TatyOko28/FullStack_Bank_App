package com.digitalbank.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;

import com.digitalbank.support.AbstractIntegrationTest;

class TransferIT extends AbstractIntegrationTest {

    @Test
    void movesMoneyAndKeepsTheLedgerBalanced() {
        TestCustomer alice = customer("100.00");
        TestCustomer bob = customer("0");

        transfer(alice, bob.iban(), "30.25", key()).then().statusCode(201).body("status", equalTo("COMPLETED"));

        assertThat(balance(alice)).isEqualByComparingTo("69.75");
        assertThat(balance(bob)).isEqualByComparingTo("30.25");
        assertLedgerConsistent();
    }

    @Test
    void replayingTheSameRequestDebitsOnlyOnce() {
        TestCustomer alice = customer("100.00");
        TestCustomer bob = customer("0");
        String key = key();

        String first = transfer(alice, bob.iban(), "40.00", key).then().statusCode(201).extract().path("id");
        String second = transfer(alice, bob.iban(), "40.00", key).then().statusCode(201).extract().path("id");

        assertThat(second).isEqualTo(first);
        assertThat(balance(alice)).isEqualByComparingTo("60");
        transfer(alice, bob.iban(), "41.00", key).then().statusCode(422).body("code", equalTo("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void aFailedTransferCanBeRetriedWithTheSameKey() {
        TestCustomer alice = customer("10.00");
        TestCustomer bob = customer("50.00");
        String key = key();

        transfer(alice, bob.iban(), "20.00", key).then().statusCode(422).body("code", equalTo("INSUFFICIENT_FUNDS"));
        transfer(bob, alice.iban(), "30.00", key()).then().statusCode(201);
        transfer(alice, bob.iban(), "20.00", key).then().statusCode(201);

        assertThat(balance(alice)).isEqualByComparingTo("20");
    }

    @Test
    void concurrentTransfersNeverOverdrawTheAccount() throws Exception {
        TestCustomer alice = customer("100.00");
        TestCustomer bob = customer("0");
        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            calls.add(() -> transfer(alice, bob.iban(), "30.00", key()).statusCode());
        }

        List<Integer> statuses = runTogether(calls);

        // 100 / 30 : trois virements passent, les autres sont refusés faute de fonds.
        assertThat(statuses).filteredOn(s -> s == 201).hasSize(3);
        assertThat(balance(alice)).isEqualByComparingTo("10");
        assertThat(balance(bob)).isEqualByComparingTo("90");
        assertLedgerConsistent();
    }

    @Test
    void concurrentReplaysOfTheSameKeyDebitOnce() throws Exception {
        TestCustomer alice = customer("100.00");
        TestCustomer bob = customer("0");
        String key = key();

        List<Integer> statuses = runTogether(java.util.Collections.nCopies(8,
                () -> transfer(alice, bob.iban(), "25.00", key).statusCode()));

        assertThat(statuses).containsOnly(201);
        assertThat(balance(alice)).isEqualByComparingTo("75");
    }

    @Test
    void oppositeTransfersDoNotDeadlock() throws Exception {
        TestCustomer alice = customer("1000.00");
        TestCustomer bob = customer("1000.00");
        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            calls.add(() -> transfer(alice, bob.iban(), "10.00", key()).statusCode());
            calls.add(() -> transfer(bob, alice.iban(), "10.00", key()).statusCode());
        }

        assertThat(runTogether(calls)).containsOnly(201);
        assertThat(balance(alice).add(balance(bob))).isEqualByComparingTo("2000");
    }

    @Test
    void customersCannotTouchOtherAccounts() {
        TestCustomer alice = customer("100.00");
        TestCustomer mallory = customer("0");

        as(mallory.token()).get("/api/v1/accounts/" + alice.accountId()).then().statusCode(404);
        as(mallory.token()).get("/api/v1/accounts/" + alice.accountId() + "/transactions").then().statusCode(404);
        TestCustomer forged = new TestCustomer(mallory.email(), mallory.token(), alice.accountId(), alice.iban());
        transfer(forged, mallory.iban(), "50.00", key()).then().statusCode(404);
        assertThat(balance(alice)).isEqualByComparingTo("100");
    }

    @Test
    void validatesTheRequest() {
        TestCustomer alice = customer("100.00");

        transfer(alice, "FR7700000000000000000000000", "10", key()).then().statusCode(422).body("code", equalTo("INVALID_IBAN"));
        transfer(alice, alice.iban(), "10", key()).then().statusCode(422).body("code", equalTo("SAME_ACCOUNT"));
        transfer(alice, alice.iban(), "-10", key()).then().statusCode(400);
        transfer(alice, alice.iban(), "0.001", key()).then().statusCode(400);
        transfer(alice, alice.iban(), "10", "x").then().statusCode(400).body("code", equalTo("INVALID_IDEMPOTENCY_KEY"));
        as(alice.token()).get("/api/v1/accounts/" + alice.accountId() + "/transactions")
                .then().statusCode(200).body("content", hasSize(1));
    }

    private static List<Integer> runTogether(List<Callable<Integer>> calls) throws Exception {
        try (var executor = Executors.newFixedThreadPool(calls.size())) {
            List<Integer> statuses = new ArrayList<>();
            for (var future : executor.invokeAll(calls)) {
                statuses.add(future.get());
            }
            return statuses;
        }
    }
}
