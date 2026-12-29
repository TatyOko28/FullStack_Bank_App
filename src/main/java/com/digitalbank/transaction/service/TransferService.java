package com.digitalbank.transaction.service;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.fraud.client.FraudScoringClient;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.dto.TransferRequest;

/** Façade des virements : interroge le scoring externe avant d'ouvrir la transaction, donc sans verrou. */
@Service
@RequiredArgsConstructor
public class TransferService {

    private final TransferExecutor executor;
    private final FraudScoringClient scoringClient;
    private final MeterRegistry metrics;

    public TransactionResponse transfer(CurrentUser user, String idempotencyKey, TransferRequest request) {
        int externalScore = scoringClient.score(user.id(), request);
        TransactionResponse response = executor.execute(user, idempotencyKey, request, externalScore);
        metrics.counter("bank.transfers", "status", response.status().name(), "currency",
                response.currency().name()).increment();
        return response;
    }
}
