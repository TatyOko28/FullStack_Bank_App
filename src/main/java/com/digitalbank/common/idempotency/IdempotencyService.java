package com.digitalbank.common.idempotency;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import java.util.function.Supplier;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.common.util.Hashing;

/**
 * Exécute une opération au plus une fois par clé.
 * La clé et l'effet métier partagent la même transaction : si l'opération échoue, la clé disparaît
 * et le client peut réessayer ; si elle réussit, tout rejeu renvoie la ressource d'origine.
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyKeyRepository repository;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public UUID execute(UUID userId, String operation, String key, String fingerprint, Supplier<UUID> work) {
        if (key == null || !key.matches("[A-Za-z0-9_-]{8,100}")) {
            throw new InvalidIdempotencyKeyException();
        }
        String hash = Hashing.sha256(fingerprint);
        UUID id = UUID.randomUUID();
        if (repository.tryInsert(id, userId, operation, key, hash) == 1) {
            UUID resourceId = work.get();
            repository.complete(id, resourceId);
            return resourceId;
        }
        IdempotencyKey existing = repository.findByUserIdAndOperationAndClientKey(userId, operation, key).orElseThrow();
        if (!existing.getRequestHash().equals(hash)) {
            throw new IdempotencyKeyReusedException();
        }
        return existing.getResourceId();
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purge() {
        repository.deleteOlderThan(clock.instant().minus(Duration.ofDays(7)));
    }
}
