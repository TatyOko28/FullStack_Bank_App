package com.digitalbank.audit.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.digitalbank.common.entity.BaseEntity;
import com.digitalbank.event.dto.DomainEvent;
import com.digitalbank.event.enums.EventType;

@Entity
@Getter
@Table(name = "audit_logs")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLog extends BaseEntity {

    @Column(name = "event_id")
    private UUID eventId;
    @Enumerated(EnumType.STRING)
    private EventType type;
    @Column(name = "aggregate_id")
    private UUID aggregateId;
    @Column(name = "user_id")
    private UUID userId;
    private String payload;
    @Column(name = "occurred_at")
    private Instant occurredAt;

    public AuditLog(DomainEvent event, String payload) {
        this.eventId = event.id();
        this.type = event.type();
        this.aggregateId = event.aggregateId();
        this.userId = event.userId();
        this.payload = payload;
        this.occurredAt = event.occurredAt();
    }
}
