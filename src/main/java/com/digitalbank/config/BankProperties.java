package com.digitalbank.config;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Toute la configuration métier, sous le préfixe {@code bank}. */
@ConfigurationProperties("bank")
public record BankProperties(Security security, Fraud fraud, Card card, Loan loan, Events events, Bootstrap bootstrap,
                             Mail mail) {

    /**
     * @param privateKey        clé RSA PKCS#8 au format PEM ({@code file:} ou {@code classpath:})
     * @param allowEphemeralKey génère une clé au démarrage si aucune n'est fournie (dev et tests uniquement)
     */
    public record Security(String issuer, String audience, String privateKey, boolean allowEphemeralKey,
                           Duration accessTokenTtl, Duration refreshTokenTtl, int maxFailedAttempts,
                           Duration lockDuration, int loginAttemptsPerMinute) {
    }

    public record Fraud(int reviewScore, int blockScore, BigDecimal highAmount, BigDecimal veryHighAmount,
                        int velocityMaxTransfers, Duration velocityWindow, BigDecimal newBeneficiaryAmount,
                        Provider provider) {

        /** Service de scoring externe, facultatif. */
        public record Provider(boolean enabled, String baseUrl, String apiKey, Duration timeout) {
        }
    }

    public record Card(String bin, String hmacSecret, BigDecimal defaultDailyLimit, BigDecimal maxDailyLimit) {
    }

    public record Loan(BigDecimal minAmount, String collectionCron) {
    }

    public record Events(String stream, String deadLetterStream, int batchSize, int maxDeliveries, Duration retryAfter,
                         long maxStreamLength) {
    }

    /** Premier administrateur, créé au démarrage s'il n'existe pas. */
    public record Bootstrap(String adminEmail, String adminPassword) {
    }

    public record Mail(boolean enabled, String from) {
    }
}
