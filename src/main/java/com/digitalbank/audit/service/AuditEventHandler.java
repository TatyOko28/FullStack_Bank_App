package com.digitalbank.audit.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.audit.entity.AuditLog;
import com.digitalbank.audit.repository.AuditLogRepository;
import com.digitalbank.event.dto.DomainEvent;
import com.digitalbank.event.mapper.DomainEventMapper;
import com.digitalbank.event.service.EventHandler;

@Component
@RequiredArgsConstructor
public class AuditEventHandler implements EventHandler {

    private final AuditLogRepository repository;
    private final DomainEventMapper mapper;

    @Override
    public String group() {
        return "audit";
    }

    @Override
    public void handle(DomainEvent event) {
        repository.save(new AuditLog(event, mapper.toPayload(event.data())));
    }
}
