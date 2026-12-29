package com.digitalbank.audit.dto;

import java.time.Instant;
import java.util.UUID;

import com.digitalbank.event.enums.EventType;

public record AuditLogResponse(UUID id, EventType type, UUID aggregateId, UUID userId, String payload,
                               Instant occurredAt) {
}
