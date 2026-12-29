package com.digitalbank.common.idempotency;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, UUID> {

    /** Renvoie 0 si la clé existe déjà ; attend la fin de la transaction concurrente qui la détient. */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO idempotency_keys (id, user_id, operation, idempotency_key, request_hash, created_at)
            VALUES (:id, :userId, :operation, :key, :hash, now())
            ON CONFLICT (user_id, operation, idempotency_key) DO NOTHING""")
    int tryInsert(UUID id, UUID userId, String operation, String key, String hash);

    @Modifying
    @Query("update IdempotencyKey k set k.resourceId = :resourceId where k.id = :id")
    void complete(UUID id, UUID resourceId);

    Optional<IdempotencyKey> findByUserIdAndOperationAndClientKey(UUID userId, String operation, String key);

    @Modifying
    @Query("delete from IdempotencyKey k where k.createdAt < :before")
    int deleteOlderThan(Instant before);
}
