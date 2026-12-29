package com.digitalbank.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import com.digitalbank.support.AbstractIntegrationTest;

class AuthFlowIT extends AbstractIntegrationTest {

    @Test
    void registersRotatesTokensAndDetectsReplay() {
        Response registered = anonymous().body(registration(uniqueEmail())).post("/api/v1/auth/register");
        registered.then().statusCode(201).body("role", equalTo("CUSTOMER"));
        String first = registered.path("refreshToken");

        Response rotated = refresh(first);
        rotated.then().statusCode(200);
        String second = rotated.path("refreshToken");
        assertThat(second).isNotEqualTo(first);

        refresh(first).then().statusCode(401).body("code", equalTo("INVALID_REFRESH_TOKEN"));
        // Le rejeu a révoqué toute la famille, y compris le jeton légitime.
        refresh(second).then().statusCode(401);
    }

    @Test
    void refusesInvalidRegistrations() {
        Map<String, Object> body = registration(uniqueEmail());
        body.put("password", "faible");
        body.put("birthDate", LocalDate.now().minusYears(10).toString());

        anonymous().body(body).post("/api/v1/auth/register").then().statusCode(400)
                .body("code", equalTo("VALIDATION_ERROR"))
                .body("fields.password", notNullValue()).body("fields.birthDate", notNullValue());
    }

    @Test
    void failedLoginsArePersistedAndLockTheAccount() {
        String email = uniqueEmail();
        anonymous().body(registration(email)).post("/api/v1/auth/register").then().statusCode(201);
        for (int i = 0; i < 5; i++) {
            tryLogin(email, "Mauvais-mot-de-passe1").then().statusCode(401);
        }
        tryLogin(email, PASSWORD).then().statusCode(401);
    }

    @Test
    void enforcesRoles() {
        TestCustomer customer = customer("0");
        anonymous().get("/api/v1/accounts").then().statusCode(401);
        as("jeton.invalide.ici").get("/api/v1/accounts").then().statusCode(401);
        as(customer.token()).get("/api/v1/admin/dashboard").then().statusCode(403);
        admin().get("/api/v1/accounts").then().statusCode(403);

        String email = "conseiller-" + UUID.randomUUID() + "@test.local";
        admin().body(Map.of("email", email, "password", PASSWORD, "role", "EMPLOYEE")).post("/api/v1/admin/users")
                .then().statusCode(201);
        String employee = login(email, PASSWORD);
        as(employee).get("/api/v1/admin/dashboard").then().statusCode(200);
        as(employee).get("/api/v1/admin/ledger/trial-balance").then().statusCode(403);
        as(employee).get("/api/v1/admin/users").then().statusCode(403);
    }

    @Test
    void exposesOnlyThePublicKey() {
        Response jwks = anonymous().get("/.well-known/jwks.json");
        jwks.then().statusCode(200).body("keys[0].kty", equalTo("RSA"));
        assertThat(jwks.<Map<String, Object>>path("keys[0]")).doesNotContainKeys("d", "p", "q");
    }

    @Test
    void documentsTheApi() {
        anonymous().get("/v3/api-docs").then().statusCode(200)
                .body("paths.'/api/v1/transfers'.post", notNullValue());
    }

    private Response refresh(String token) {
        return anonymous().body(Map.of("refreshToken", token)).post("/api/v1/auth/refresh");
    }

    private Response tryLogin(String email, String password) {
        return anonymous().body(Map.of("email", email, "password", password)).post("/api/v1/auth/login");
    }
}
