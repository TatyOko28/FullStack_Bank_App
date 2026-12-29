package com.digitalbank.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.digitalbank.config.BankProperties;
import com.digitalbank.notification.dto.NotificationResponse;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender sender;
    private final BankProperties properties;

    public void send(String to, NotificationResponse notification) {
        if (!properties.mail().enabled()) {
            return;
        }
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(properties.mail().from());
        mail.setTo(to);
        mail.setSubject(notification.title());
        mail.setText(notification.message() + "\n\nDigital Bank\nNous ne demandons jamais votre mot de passe par e-mail.");
        try {
            sender.send(mail);
        } catch (MailException e) {
            log.warn("E-mail {} non envoyé : {}", notification.id(), e.getMessage());
        }
    }
}
