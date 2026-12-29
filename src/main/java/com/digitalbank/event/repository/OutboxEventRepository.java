package com.digitalbank.event.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.digitalbank.event.entity.OutboxEvent;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    /** SKIP LOCKED : plusieurs instances se partagent le travail sans se bloquer. */
    @Query(nativeQuery = true, value = """
            SELECT * FROM outbox_events WHERE published_at IS NULL
            ORDER BY seq LIMIT :batchSize FOR UPDATE SKIP LOCKED""")
    List<OutboxEvent> lockPending(int batchSize);

    @Modifying
    @Query("delete from OutboxEvent e where e.publishedAt < :before")
    void deletePublishedBefore(Instant before);
}
