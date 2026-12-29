package com.digitalbank.event.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.digitalbank.event.enums.EventType;

/** Événement tel qu'il circule dans Redis Streams. */
public record DomainEvent(UUID id, EventType type, UUID aggregateId, UUID userId, Map<String, String> data,
                          Instant occurredAt) {
}
