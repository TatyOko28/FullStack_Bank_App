package com.digitalbank.card.exception;

import com.digitalbank.common.exception.BusinessRuleException;

public class CardNotUsableException extends BusinessRuleException {

    public CardNotUsableException(String message) {
        super("CARD_NOT_USABLE", message);
    }
}
