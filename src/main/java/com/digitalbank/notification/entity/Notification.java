package com.digitalbank.notification.entity;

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
@Table(name = "notifications")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

    @Column(name = "user_id")
    private UUID userId;
    @Enumerated(EnumType.STRING)
    private EventType type;
    private String title;
    private String message;
    @Column(name = "read_at")
    private Instant readAt;

    public Notification(UUID userId, EventType type, String title, String message) {
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.message = message;
    }
}
