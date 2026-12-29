package com.digitalbank.event.service;

import com.digitalbank.event.dto.DomainEvent;

/** Un gestionnaire = un groupe de consommateurs Redis : chaque groupe reçoit tous les événements. */
public interface EventHandler {

    String group();

    /** Appelé dans une transaction, au plus une fois par événement validé. */
    void handle(DomainEvent event);
}
