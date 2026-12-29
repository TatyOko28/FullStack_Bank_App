package com.digitalbank.card.exception;

import com.digitalbank.common.exception.BusinessRuleException;

public class CardLimitExceededException extends BusinessRuleException {

    public CardLimitExceededException() {
        super("CARD_LIMIT_EXCEEDED", "Plafond quotidien de la carte dépassé");
    }
}
