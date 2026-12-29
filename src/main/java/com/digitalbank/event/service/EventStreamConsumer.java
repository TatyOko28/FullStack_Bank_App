package com.digitalbank.event.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessage;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.digitalbank.config.BankProperties;
import com.digitalbank.event.mapper.DomainEventMapper;

/**
 * Lit le flux pour chaque groupe. Un message n'est acquitté qu'après traitement ; sinon il est repris,
 * éventuellement par une autre instance, puis écarté vers le flux des rejets après trop d'échecs.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventStreamConsumer {

    private final StringRedisTemplate redis;
    private final List<EventHandler> handlers;
    private final EventProcessor processor;
    private final DomainEventMapper mapper;
    private final BankProperties properties;
    private final String consumerName = UUID.randomUUID().toString();

    @Scheduled(fixedDelay = 300)
    public void poll() {
        BankProperties.Events events = properties.events();
        for (EventHandler handler : handlers) {
            try {
                List<MapRecord<String, String, String>> records = redis.<String, String>opsForStream().read(
                        Consumer.from(handler.group(), consumerName),
                        StreamReadOptions.empty().count(events.batchSize()),
                        StreamOffset.create(events.stream(), ReadOffset.lastConsumed()));
                if (records != null) {
                    records.forEach(message -> consume(handler, message));
                }
            } catch (RuntimeException e) {
                // Premier démarrage, ou Redis vidé : le groupe n'existe pas encore.
                createGroup(handler.group(), e);
            }
        }
    }

    /** Reprend les messages restés sans acquittement (échec ou instance arrêtée). */
    @Scheduled(fixedDelay = 10_000, initialDelay = 10_000)
    public void retryPending() {
        BankProperties.Events events = properties.events();
        for (EventHandler handler : handlers) {
            try {
                var pending = redis.opsForStream()
                        .pending(events.stream(), handler.group(), Range.unbounded(), events.batchSize());
                for (PendingMessage message : pending) {
                    if (message.getElapsedTimeSinceLastDelivery().compareTo(events.retryAfter()) >= 0) {
                        retry(handler, message);
                    }
                }
            } catch (RuntimeException e) {
                log.debug("Reprise impossible pour {} : {}", handler.group(), e.getMessage());
            }
        }
    }

    private void retry(EventHandler handler, PendingMessage pending) {
        BankProperties.Events events = properties.events();
        List<MapRecord<String, String, String>> claimed = redis.<String, String>opsForStream().claim(
                events.stream(), handler.group(), consumerName, events.retryAfter(), pending.getId());
        for (MapRecord<String, String, String> message : claimed) {
            if (pending.getTotalDeliveryCount() >= events.maxDeliveries()) {
                log.error("Événement {} abandonné par {} après {} essais", message.getId(), handler.group(),
                        pending.getTotalDeliveryCount());
                Map<String, String> rejected = new LinkedHashMap<>(message.getValue());
                rejected.put("group", handler.group());
                redis.<String, String>opsForStream()
                        .add(StreamRecords.mapBacked(rejected).withStreamKey(events.deadLetterStream()));
                acknowledge(handler, message.getId());
            } else {
                consume(handler, message);
            }
        }
    }

    private void consume(EventHandler handler, MapRecord<String, String, String> message) {
        try {
            processor.process(handler, mapper.fromStream(message.getValue()));
            acknowledge(handler, message.getId());
        } catch (RuntimeException e) {
            log.warn("Échec de {} sur {}, nouvel essai plus tard", handler.group(), message.getId(), e);
        }
    }

    private void acknowledge(EventHandler handler, RecordId id) {
        redis.opsForStream().acknowledge(properties.events().stream(), handler.group(), id);
    }

    private void createGroup(String group, RuntimeException cause) {
        try {
            redis.opsForStream().createGroup(properties.events().stream(), ReadOffset.from("0"), group);
            log.info("Groupe de consommateurs {} créé", group);
        } catch (RuntimeException e) {
            log.warn("Lecture du flux impossible pour {} : {}", group, cause.getMessage());
        }
    }
}
