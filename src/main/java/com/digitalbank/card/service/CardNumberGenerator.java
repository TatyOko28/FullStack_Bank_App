package com.digitalbank.card.service;

import java.security.SecureRandom;
import java.time.LocalDate;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.card.validator.Luhn;
import com.digitalbank.common.util.Hashing;
import com.digitalbank.config.BankProperties;

@Component
@RequiredArgsConstructor
public class CardNumberGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final BankProperties properties;

    public String newNumber() {
        StringBuilder number = new StringBuilder(properties.card().bin());
        while (number.length() < 15) {
            number.append(RANDOM.nextInt(10));
        }
        return number.append(Luhn.checkDigit(number.toString())).toString();
    }

    /** Recalculable à partir du secret, donc jamais stocké. */
    public String cvv(String number, LocalDate expiresOn) {
        String mac = Hashing.hmacSha256(properties.card().hmacSecret(), "cvv|" + number + "|" + expiresOn);
        return String.format("%03d", Integer.parseInt(mac.substring(0, 7), 16) % 1000);
    }

    public String fingerprint(String number) {
        return Hashing.hmacSha256(properties.card().hmacSecret(), "pan|" + number);
    }
}
