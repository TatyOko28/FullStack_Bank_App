package com.digitalbank.event.service;

import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.event.entity.OutboxEvent;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.mapper.DomainEventMapper;
import com.digitalbank.event.repository.OutboxEventRepository;

/** Point d'entrée unique pour émettre un événement métier. */
@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxEventRepository repository;
    private final DomainEventMapper mapper;

    /** MANDATORY : un événement n'a de sens que dans la transaction qui modifie la donnée. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(EventType type, UUID aggregateId, UUID userId, Map<String, String> data) {
        repository.save(new OutboxEvent(type, aggregateId, userId, mapper.toPayload(data)));
    }
}
