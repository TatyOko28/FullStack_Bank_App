package com.digitalbank.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.notification.dto.NotificationCreated;

/** Diffuse la notification une fois enregistrée. Un échec ici n'affecte jamais l'opération bancaire. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDispatcher {

    private final NotificationPushChannel push;
    private final EmailService email;
    private final UserRepository users;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void dispatch(NotificationCreated event) {
        try {
            push.publish(event);
        } catch (RuntimeException e) {
            log.warn("Notification temps réel non envoyée : {}", e.getMessage());
        }
        users.findById(event.userId()).ifPresent(user -> email.send(user.getEmail(), event.notification()));
    }
}
