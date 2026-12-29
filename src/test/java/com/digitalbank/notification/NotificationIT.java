package com.digitalbank.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.digitalbank.support.AbstractIntegrationTest;

/** Vérifie la chaîne complète : outbox, Redis Streams, consommateur, notification et audit. */
class NotificationIT extends AbstractIntegrationTest {

    @Test
    void theBeneficiaryIsNotifiedExactlyOnce() {
        TestCustomer alice = customer("100.00");
        TestCustomer bob = customer("0");
        transfer(alice, bob.iban(), "12.34", key()).then().statusCode(201);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(types(bob)).contains("TRANSFER_RECEIVED", "KYC_VERIFIED", "ACCOUNT_OPENED"));

        assertThat(types(bob)).filteredOn("TRANSFER_RECEIVED"::equals).hasSize(1);
        assertThat(types(alice)).doesNotContain("TRANSFER_RECEIVED");
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> assertThat(admin()
                .get("/api/v1/admin/audit?size=100").then().statusCode(200).extract().<List<String>>path("content.type"))
                .contains("TRANSFER_RECEIVED"));

        as(bob.token()).post("/api/v1/notifications/read-all").then().statusCode(204);
        assertThat(as(bob.token()).get("/api/v1/notifications/unread-count").<Integer>path("unread")).isZero();
    }

    private List<String> types(TestCustomer customer) {
        return as(customer.token()).get("/api/v1/notifications").then().statusCode(200).extract().path("content.type");
    }
}
