package com.digitalbank.event.mapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import com.digitalbank.event.dto.DomainEvent;
import com.digitalbank.event.entity.OutboxEvent;
import com.digitalbank.event.enums.EventType;

@Component
@RequiredArgsConstructor
public class DomainEventMapper {

    private final JsonMapper json;

    public String toPayload(Map<String, String> data) {
        return json.writeValueAsString(data);
    }

    public Map<String, String> toStream(OutboxEvent event) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("id", event.getId().toString());
        fields.put("type", event.getType().name());
        fields.put("aggregateId", event.getAggregateId().toString());
        fields.put("userId", event.getUserId() == null ? "" : event.getUserId().toString());
        fields.put("payload", event.getPayload());
        fields.put("occurredAt", event.getCreatedAt().toString());
        return fields;
    }

    @SuppressWarnings("unchecked")
    public DomainEvent fromStream(Map<String, String> fields) {
        String userId = fields.get("userId");
        return new DomainEvent(UUID.fromString(fields.get("id")), EventType.valueOf(fields.get("type")),
                UUID.fromString(fields.get("aggregateId")), userId.isEmpty() ? null : UUID.fromString(userId),
                json.readValue(fields.get("payload"), Map.class), Instant.parse(fields.get("occurredAt")));
    }
}
