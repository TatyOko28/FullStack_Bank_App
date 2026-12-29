package com.digitalbank.notification.dto;

import java.time.Instant;
import java.util.UUID;

import com.digitalbank.event.enums.EventType;

public record NotificationResponse(UUID id, EventType type, String title, String message, boolean read,
                                   Instant createdAt) {
}
