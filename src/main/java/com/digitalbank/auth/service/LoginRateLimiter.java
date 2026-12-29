package com.digitalbank.auth.service;

import java.time.Duration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.digitalbank.auth.exception.TooManyAttemptsException;
import com.digitalbank.config.BankProperties;

/** Compteur partagé entre toutes les instances grâce à Redis. */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginRateLimiter {

    private final StringRedisTemplate redis;
    private final BankProperties properties;

    public void check(String clientIp) {
        long count;
        try {
            String key = "bank:login:" + clientIp;
            Long value = redis.opsForValue().increment(key);
            count = value == null ? 0 : value;
            if (count == 1) {
                redis.expire(key, Duration.ofMinutes(1));
            }
        } catch (RuntimeException e) {
            // Redis indisponible : le blocage par compte, en base, continue de protéger.
            log.warn("Limiteur de connexion indisponible : {}", e.getMessage());
            return;
        }
        if (count > properties.security().loginAttemptsPerMinute()) {
            throw new TooManyAttemptsException();
        }
    }
}
