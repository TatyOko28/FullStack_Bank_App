package com.digitalbank.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

import java.util.Map;

import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import com.digitalbank.support.AbstractIntegrationTest;

class CardIT extends AbstractIntegrationTest {

    @Test
    void paysWithinTheDailyLimitOnly() {
        TestCustomer alice = customer("1000.00");
        Response issued = as(alice.token()).body(Map.of("accountId", alice.accountId(), "type", "VIRTUAL"))
                .post("/api/v1/cards");
        issued.then().statusCode(201).header("Cache-Control", containsString("no-store"));
        String id = issued.path("card.id");
        String number = issued.path("number");
        // Le numéro complet n'est plus jamais renvoyé.
        as(alice.token()).get("/api/v1/cards").then().statusCode(200).body(not(containsString(number)));

        pay(alice, id, "450.00").then().statusCode(201).body("type", equalTo("CARD_PAYMENT"));
        pay(alice, id, "50.01").then().statusCode(422).body("code", equalTo("CARD_LIMIT_EXCEEDED"));
        assertThat(balance(alice)).isEqualByComparingTo("550");

        as(alice.token()).post("/api/v1/cards/" + id + "/freeze").then().statusCode(200);
        pay(alice, id, "1.00").then().statusCode(422).body("code", equalTo("CARD_NOT_USABLE"));
        as(alice.token()).post("/api/v1/cards/" + id + "/unfreeze").then().statusCode(200);
        pay(alice, id, "1.00").then().statusCode(201);
        as(alice.token()).post("/api/v1/cards/" + id + "/block").then().statusCode(200);
        as(alice.token()).post("/api/v1/cards/" + id + "/unfreeze").then().statusCode(422);

        TestCustomer mallory = customer("0");
        as(mallory.token()).post("/api/v1/cards/" + id + "/freeze").then().statusCode(404);
        assertLedgerConsistent();
    }

    private Response pay(TestCustomer customer, String cardId, String amount) {
        return as(customer.token()).header("Idempotency-Key", key()).body(Map.of("amount", amount, "merchant", "Librairie"))
                .post("/api/v1/cards/" + cardId + "/payments");
    }
}
