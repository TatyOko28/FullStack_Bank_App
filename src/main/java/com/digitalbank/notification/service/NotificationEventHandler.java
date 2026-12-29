package com.digitalbank.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.digitalbank.event.dto.DomainEvent;
import com.digitalbank.event.service.EventHandler;
import com.digitalbank.notification.dto.NotificationCreated;
import com.digitalbank.notification.entity.Notification;
import com.digitalbank.notification.mapper.NotificationMapper;
import com.digitalbank.notification.repository.NotificationRepository;

@Component
@RequiredArgsConstructor
public class NotificationEventHandler implements EventHandler {

    private final NotificationRepository repository;
    private final NotificationMapper mapper;
    private final ApplicationEventPublisher events;

    @Override
    public String group() {
        return "notifications";
    }

    @Override
    public void handle(DomainEvent event) {
        if (event.userId() == null) {
            return;
        }
        Notification notification = repository.save(mapper.toEntity(event));
        events.publishEvent(new NotificationCreated(event.userId(), mapper.toResponse(notification)));
    }
}
