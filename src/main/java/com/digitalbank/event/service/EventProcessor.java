package com.digitalbank.event.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.event.dto.DomainEvent;

/** Déduplique et traite un événement dans une seule transaction. */
@Service
@RequiredArgsConstructor
public class EventProcessor {

    private final JdbcClient jdbc;

    @Transactional
    public void process(EventHandler handler, DomainEvent event) {
        int inserted = jdbc.sql("""
                INSERT INTO processed_events (consumer, event_id) VALUES (:consumer, :eventId)
                ON CONFLICT DO NOTHING""")
                .param("consumer", handler.group()).param("eventId", event.id()).update();
        if (inserted == 1) {
            handler.handle(event);
        }
    }

    @Scheduled(cron = "0 45 3 * * *")
    @Transactional
    public void purge() {
        jdbc.sql("DELETE FROM processed_events WHERE processed_at < now() - INTERVAL '30 days'").update();
    }
}
