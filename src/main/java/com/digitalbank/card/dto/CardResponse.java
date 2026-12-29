package com.digitalbank.card.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.digitalbank.card.enums.CardStatus;
import com.digitalbank.card.enums.CardType;

public record CardResponse(UUID id, UUID accountId, CardType type, String holderName, String maskedNumber,
                           String expiry, BigDecimal dailyLimit, CardStatus status) {
}
