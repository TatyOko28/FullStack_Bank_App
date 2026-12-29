package com.digitalbank.auth.service;

import java.util.Locale;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.digitalbank.auth.enums.Role;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.auth.validator.StrongPasswordValidator;
import com.digitalbank.config.BankProperties;

/** Crée le premier administrateur à partir de la configuration (secret Kubernetes en production). */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final BankProperties properties;
    private final UserRepository users;
    private final AuthService authService;

    @Override
    public void run(ApplicationArguments args) {
        BankProperties.Bootstrap bootstrap = properties.bootstrap();
        if (bootstrap == null || bootstrap.adminEmail() == null || bootstrap.adminEmail().isBlank()
                || users.existsByEmail(bootstrap.adminEmail().toLowerCase(Locale.ROOT))) {
            return;
        }
        if (!new StrongPasswordValidator().isValid(bootstrap.adminPassword(), null)) {
            throw new IllegalStateException("bank.bootstrap.admin-password est trop faible");
        }
        authService.createUser(bootstrap.adminEmail(), bootstrap.adminPassword(), Role.ADMIN);
        log.info("Administrateur initial créé : {}", bootstrap.adminEmail());
    }
}
