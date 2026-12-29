package com.digitalbank.card.validator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.card.entity.Card;
import com.digitalbank.card.enums.CardStatus;
import com.digitalbank.card.exception.CardLimitExceededException;
import com.digitalbank.card.exception.CardNotUsableException;
import com.digitalbank.card.repository.CardRepository;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.config.BankProperties;

@Component
@RequiredArgsConstructor
public class CardValidator {

    private static final int MAX_CARDS = 5;

    private final CardRepository cards;
    private final BankProperties properties;

    public void validateIssue(UUID userId) {
        if (cards.countUsable(userId) >= MAX_CARDS) {
            throw new BusinessRuleException("TOO_MANY_CARDS", "Nombre maximal de cartes atteint");
        }
    }

    public void validateLimit(BigDecimal limit) {
        if (limit.compareTo(properties.card().maxDailyLimit()) > 0) {
            throw new BusinessRuleException("LIMIT_TOO_HIGH",
                    "Le plafond ne peut pas dépasser " + properties.card().maxDailyLimit());
        }
    }

    public void validatePayment(Card card, BigDecimal spentToday, BigDecimal amount, LocalDate today) {
        if (card.getStatus() != CardStatus.ACTIVE) {
            throw new CardNotUsableException("Cette carte est suspendue ou en opposition");
        }
        if (card.getExpiresOn().isBefore(today)) {
            throw new CardNotUsableException("Cette carte a expiré");
        }
        if (spentToday.add(amount).compareTo(card.getDailyLimit()) > 0) {
            throw new CardLimitExceededException();
        }
    }
}
