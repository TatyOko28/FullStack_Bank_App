package com.digitalbank.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.digitalbank.event.dto.DomainEvent;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.notification.entity.Notification;
import com.digitalbank.notification.mapper.NotificationMapper;

class NotificationMapperTest {

    private final NotificationMapper mapper = new NotificationMapper();

    @ParameterizedTest
    @EnumSource(EventType.class)
    void everyEventHasACompleteText(EventType type) {
        Map<String, String> data = new HashMap<>();
        for (String key : List.of("name", "comment", "iban", "status", "amount", "currency", "to", "from", "reference",
                "last4", "merchant")) {
            data.put(key, "x");
        }
        Notification notification = mapper.toEntity(new DomainEvent(UUID.randomUUID(), type, UUID.randomUUID(),
                UUID.randomUUID(), data, Instant.now()));

        assertThat(notification.getTitle()).isNotBlank().doesNotContain("{");
        assertThat(notification.getMessage()).isNotBlank().doesNotContain("{");
    }
}
