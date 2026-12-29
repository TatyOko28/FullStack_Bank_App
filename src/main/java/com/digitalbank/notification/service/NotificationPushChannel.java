package com.digitalbank.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import com.digitalbank.notification.dto.NotificationCreated;

/**
 * Relaie les notifications vers les navigateurs. Redis Pub/Sub les transmet à toutes les instances,
 * car le client peut être connecté à une autre que celle qui a traité l'événement.
 */
@Component
@RequiredArgsConstructor
public class NotificationPushChannel implements MessageListener {

    public static final String TOPIC = "bank:push";

    private final StringRedisTemplate redis;
    private final SimpMessagingTemplate websocket;
    private final JsonMapper json;

    public void publish(NotificationCreated event) {
        redis.convertAndSend(TOPIC, json.writeValueAsString(event));
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        NotificationCreated event = json.readValue(message.getBody(), NotificationCreated.class);
        websocket.convertAndSendToUser(event.userId().toString(), "/queue/notifications", event.notification());
    }
}
