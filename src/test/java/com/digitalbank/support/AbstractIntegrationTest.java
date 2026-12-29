package com.digitalbank.support;

import static io.restassured.RestAssured.given;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Démarre l'application complète contre de vrais PostgreSQL et Redis, partagés par tous les tests. */
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    protected static final String PASSWORD = "Password123!";

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @LocalServerPort
    protected int port;
    private String adminToken;

    /** Client vérifié avec un compte courant en euros. */
    public record TestCustomer(String email, String token, String accountId, String iban) {
    }

    protected RequestSpecification anonymous() {
        return given().port(port).contentType(ContentType.JSON);
    }

    protected RequestSpecification as(String token) {
        return anonymous().header("Authorization", "Bearer " + token);
    }

    protected RequestSpecification admin() {
        if (adminToken == null) {
            adminToken = login("admin@test.local", PASSWORD);
        }
        return as(adminToken);
    }

    protected String login(String email, String password) {
        return anonymous().body(Map.of("email", email, "password", password)).post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("accessToken");
    }

    protected static Map<String, Object> registration(String email) {
        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("password", PASSWORD);
        body.put("firstName", "Test");
        body.put("lastName", "Client");
        body.put("phone", "+33 612345678");
        body.put("birthDate", "1990-01-01");
        body.put("address", "1 rue du Test");
        body.put("city", "Paris");
        body.put("country", "FR");
        return body;
    }

    protected static String uniqueEmail() {
        return "client-" + UUID.randomUUID() + "@test.local";
    }

    protected TestCustomer customer(String initialBalance) {
        String email = uniqueEmail();
        String token = anonymous().body(registration(email)).post("/api/v1/auth/register")
                .then().statusCode(201).extract().path("accessToken");
        String customerId = as(token).get("/api/v1/customers/me").then().statusCode(200).extract().path("id");
        admin().body(Map.of("approved", true)).patch("/api/v1/admin/customers/" + customerId + "/kyc")
                .then().statusCode(200);
        Response account = as(token).body(Map.of("type", "CHECKING", "currency", "EUR")).post("/api/v1/accounts");
        account.then().statusCode(201);
        TestCustomer customer = new TestCustomer(email, token, account.path("id"), account.path("iban"));
        if (new BigDecimal(initialBalance).signum() > 0) {
            admin().header("Idempotency-Key", key())
                    .body(Map.of("iban", customer.iban(), "amount", initialBalance, "description", "Dépôt initial"))
                    .post("/api/v1/admin/cash/deposits").then().statusCode(201);
        }
        return customer;
    }

    protected Response transfer(TestCustomer from, String toIban, String amount, String key) {
        return as(from.token()).header("Idempotency-Key", key)
                .body(Map.of("sourceAccountId", from.accountId(), "destinationIban", toIban, "amount", amount,
                        "description", "Virement de test"))
                .post("/api/v1/transfers");
    }

    protected BigDecimal balance(TestCustomer customer, String property) {
        Object value = as(customer.token()).get("/api/v1/accounts/" + customer.accountId())
                .then().statusCode(200).extract().path(property);
        return new BigDecimal(value.toString());
    }

    protected BigDecimal balance(TestCustomer customer) {
        return balance(customer, "balance");
    }

    protected void assertLedgerConsistent() {
        admin().get("/api/v1/admin/ledger/reconciliation").then().statusCode(200)
                .body("consistent", org.hamcrest.Matchers.is(true));
    }

    protected static String key() {
        return UUID.randomUUID().toString();
    }
}
