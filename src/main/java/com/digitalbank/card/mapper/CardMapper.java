package com.digitalbank.card.mapper;

import org.springframework.stereotype.Component;

import com.digitalbank.card.dto.CardResponse;
import com.digitalbank.card.entity.Card;

@Component
public class CardMapper {

    public CardResponse toResponse(Card c) {
        return new CardResponse(c.getId(), c.getAccountId(), c.getType(), c.getHolderName(),
                "•••• •••• •••• " + c.getLast4(),
                String.format("%02d/%02d", c.getExpiresOn().getMonthValue(), c.getExpiresOn().getYear() % 100),
                c.getDailyLimit(), c.getStatus());
    }
}
