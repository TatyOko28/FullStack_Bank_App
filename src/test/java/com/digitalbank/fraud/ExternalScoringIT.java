package com.digitalbank.fraud;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.hamcrest.Matchers.is;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.digitalbank.support.AbstractIntegrationTest;

/** WireMock joue le rôle du service de scoring externe. */
class ExternalScoringIT extends AbstractIntegrationTest {

    private static final WireMockServer PROVIDER = new WireMockServer(options().dynamicPort());

    static {
        PROVIDER.start();
    }

    @DynamicPropertySource
    static void provider(DynamicPropertyRegistry registry) {
        registry.add("bank.fraud.provider.enabled", () -> true);
        registry.add("bank.fraud.provider.base-url", PROVIDER::baseUrl);
        registry.add("bank.fraud.provider.api-key", () -> "cle-de-test");
        registry.add("bank.fraud.provider.timeout", () -> "500ms");
    }

    @BeforeEach
    void reset() {
        PROVIDER.resetAll();
    }

    @Test
    void blocksWhenTheProviderReportsAHighRisk() {
        PROVIDER.stubFor(post("/v1/scores").willReturn(okJson("{\"score\": 95}")));

        expectStatus("REJECTED");
        PROVIDER.verify(postRequestedFor(urlEqualTo("/v1/scores")).withHeader("X-Api-Key", equalTo("cle-de-test"))
                .withRequestBody(matchingJsonPath("$.destinationIban")));
    }

    @Test
    void localRulesTakeOverWhenTheProviderFails() {
        PROVIDER.stubFor(post("/v1/scores").willReturn(aResponse().withStatus(503)));
        expectStatus("COMPLETED");
    }

    @Test
    void aSlowProviderDoesNotBlockTransfers() {
        PROVIDER.stubFor(post("/v1/scores").willReturn(okJson("{\"score\": 95}").withFixedDelay(3000)));
        expectStatus("COMPLETED");
    }

    private void expectStatus(String status) {
        transfer(customer("100.00"), customer("0").iban(), "10.00", key()).then().statusCode(201).body("status", is(status));
    }
}
