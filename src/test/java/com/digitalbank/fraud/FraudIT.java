package com.digitalbank.fraud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

import java.util.Map;

import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import com.digitalbank.support.AbstractIntegrationTest;

class FraudIT extends AbstractIntegrationTest {

    @Test
    void suspendsThenReleasesALargeTransfer() {
        TestCustomer alice = customer("20000.00");
        TestCustomer bob = customer("0");

        String id = suspended(alice, bob);
        assertThat(balance(alice)).isEqualByComparingTo("20000");
        assertThat(balance(alice, "available")).isEqualByComparingTo("14000");
        // Le bénéficiaire ne sait rien tant que le virement n'est pas exécuté.
        as(bob.token()).get("/api/v1/transactions/" + id).then().statusCode(404);

        decide(id, "approve").then().statusCode(200).body("status", equalTo("APPROVED"));

        assertThat(balance(alice)).isEqualByComparingTo("14000");
        assertThat(balance(bob)).isEqualByComparingTo("6000");
        assertLedgerConsistent();
    }

    @Test
    void rejectionReleasesTheFundsAndCannotBeReplayed() {
        TestCustomer alice = customer("20000.00");
        String id = suspended(alice, customer("0"));

        decide(id, "reject").then().statusCode(200);

        assertThat(balance(alice, "available")).isEqualByComparingTo("20000");
        decide(id, "approve").then().statusCode(422).body("code", equalTo("ALREADY_PROCESSED"));
    }

    @Test
    void blocksAnObviousAccountDrain() {
        TestCustomer alice = customer("30000.00");

        transfer(alice, customer("0").iban(), "29500.00", key()).then().statusCode(201)
                .body("status", equalTo("REJECTED")).body("failureReason", containsString("sécurité"));
        assertThat(balance(alice, "available")).isEqualByComparingTo("30000");
    }

    private String suspended(TestCustomer from, TestCustomer to) {
        return transfer(from, to.iban(), "6000.00", key()).then().statusCode(201)
                .body("status", equalTo("PENDING_REVIEW")).extract().path("id");
    }

    private Response decide(String transactionId, String decision) {
        String caseId = admin().get("/api/v1/admin/fraud/cases?size=100").then().statusCode(200).extract()
                .path("content.find { it.transaction.id == '" + transactionId + "' }.id");
        return admin().body(Map.of("comment", "test")).post("/api/v1/admin/fraud/cases/" + caseId + "/" + decision);
    }
}
