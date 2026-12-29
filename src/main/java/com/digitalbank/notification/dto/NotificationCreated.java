package com.digitalbank.notification.dto;

import java.util.UUID;

/** Événement interne, traité après validation de la transaction. */
public record NotificationCreated(UUID userId, NotificationResponse notification) {
}
