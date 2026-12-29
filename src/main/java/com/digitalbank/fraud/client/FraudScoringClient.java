package com.digitalbank.fraud.client;

import java.math.BigDecimal;
import java.util.UUID;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.digitalbank.config.BankProperties;
import com.digitalbank.transaction.dto.TransferRequest;

/** Client du service de scoring externe. Une panne n'arrête pas les virements : les règles locales suffisent. */
@Slf4j
@Component
public class FraudScoringClient {

    record ScoreRequest(UUID userId, String destinationIban, BigDecimal amount) {
    }

    record ScoreResponse(int score) {
    }

    private final BankProperties.Fraud.Provider provider;
    private final RestClient client;
    private final MeterRegistry metrics;

    public FraudScoringClient(BankProperties properties, RestClient.Builder builder, MeterRegistry metrics) {
        this.provider = properties.fraud().provider();
        this.metrics = metrics;
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                java.net.http.HttpClient.newBuilder().version(java.net.http.HttpClient.Version.HTTP_1_1)
                        .connectTimeout(provider.timeout()).build());
        factory.setReadTimeout(provider.timeout());
        this.client = builder.baseUrl(provider.baseUrl()).requestFactory(factory).build();
    }

    /** @return un score de 0 (sûr) à 100, ou 0 si le service est désactivé ou indisponible */
    public int score(UUID userId, TransferRequest request) {
        if (!provider.enabled()) {
            return 0;
        }
        try {
            ScoreResponse response = client.post().uri("/v1/scores")
                    .header("X-Api-Key", provider.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ScoreRequest(userId, request.destinationIban(), request.amount()))
                    .retrieve().body(ScoreResponse.class);
            return response == null ? 0 : response.score();
        } catch (RestClientException e) {
            metrics.counter("bank.fraud.provider.errors").increment();
            log.warn("Scoring externe indisponible, règles locales seules : {}", e.getMessage());
            return 0;
        }
    }
}
