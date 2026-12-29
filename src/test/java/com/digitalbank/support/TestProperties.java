package com.digitalbank.support;

import java.math.BigDecimal;
import java.time.Duration;

import com.digitalbank.config.BankProperties;

/** Configuration métier utilisée par les tests unitaires, identique à application.yaml. */
public final class TestProperties {

    private TestProperties() {
    }

    public static BankProperties create() {
        return new BankProperties(
                new BankProperties.Security("https://bank.local", "digital-bank-api", "", true, Duration.ofMinutes(15),
                        Duration.ofHours(12), 5, Duration.ofMinutes(15), 20),
                new BankProperties.Fraud(50, 90, new BigDecimal("5000"), new BigDecimal("20000"), 5,
                        Duration.ofMinutes(10), new BigDecimal("1000"),
                        new BankProperties.Fraud.Provider(false, "http://localhost:9999", "", Duration.ofMillis(500))),
                new BankProperties.Card("999900", "secret-de-test", new BigDecimal("500"), new BigDecimal("3000")),
                new BankProperties.Loan(new BigDecimal("500"), "0 0 6 * * *"),
                new BankProperties.Events("bank:events", "bank:events:rejected", 100, 5, Duration.ofSeconds(30), 1000),
                new BankProperties.Bootstrap("", ""),
                new BankProperties.Mail(false, "no-reply@bank.local"));
    }
}
