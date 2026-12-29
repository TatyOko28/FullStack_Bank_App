package com.digitalbank.event.entity;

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
import com.digitalbank.event.enums.EventType;

@Entity
@Getter
@Table(name = "outbox_events")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxEvent extends BaseEntity {

    @Enumerated(EnumType.STRING)
    private EventType type;
    @Column(name = "aggregate_id")
    private UUID aggregateId;
    @Column(name = "user_id")
    private UUID userId;
    private String payload;
    @Column(name = "published_at")
    private Instant publishedAt;

    public OutboxEvent(EventType type, UUID aggregateId, UUID userId, String payload) {
        this.type = type;
        this.aggregateId = aggregateId;
        this.userId = userId;
        this.payload = payload;
    }

    public void published(Instant now) {
        publishedAt = now;
    }
}
