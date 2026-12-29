package com.digitalbank.event.service;

import java.time.Clock;
import java.time.Duration;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.config.BankProperties;
import com.digitalbank.event.entity.OutboxEvent;
import com.digitalbank.event.mapper.DomainEventMapper;
import com.digitalbank.event.repository.OutboxEventRepository;

/**
 * Copie les événements validés en base vers Redis Streams.
 * En cas de panne entre l'envoi et le COMMIT, l'événement repart : livraison « au moins une fois ».
 */
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxEventRepository repository;
    private final DomainEventMapper mapper;
    private final StringRedisTemplate redis;
    private final BankProperties properties;
    private final Clock clock;

    @Scheduled(fixedDelay = 500)
    @Transactional
    public void relay() {
        BankProperties.Events events = properties.events();
        for (OutboxEvent event : repository.lockPending(events.batchSize())) {
            redis.<String, String>opsForStream()
                    .add(StreamRecords.mapBacked(mapper.toStream(event)).withStreamKey(events.stream()));
            event.published(clock.instant());
        }
    }

    @Scheduled(cron = "0 15 3 * * *")
    @Transactional
    public void purge() {
        repository.deletePublishedBefore(clock.instant().minus(Duration.ofDays(7)));
        redis.opsForStream().trim(properties.events().stream(), properties.events().maxStreamLength(), true);
    }
}
