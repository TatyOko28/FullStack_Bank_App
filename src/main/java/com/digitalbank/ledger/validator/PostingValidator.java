package com.digitalbank.ledger.validator;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Component;

import com.digitalbank.common.enums.Currency;
import com.digitalbank.ledger.dto.Posting;
import com.digitalbank.ledger.enums.EntryDirection;
import com.digitalbank.ledger.exception.UnbalancedEntryException;

@Component
public class PostingValidator {

    public Currency validate(List<Posting> postings) {
        if (postings.size() < 2) {
            throw new UnbalancedEntryException("Une écriture comporte au moins deux lignes");
        }
        Currency currency = postings.getFirst().account().getCurrency();
        BigDecimal difference = BigDecimal.ZERO;
        for (Posting posting : postings) {
            if (posting.amount().signum() <= 0 || posting.amount().scale() > 2) {
                throw new UnbalancedEntryException("Montant de ligne invalide : " + posting.amount());
            }
            if (posting.account().getCurrency() != currency) {
                throw new UnbalancedEntryException("Une écriture ne mélange pas les devises");
            }
            difference = posting.direction() == EntryDirection.DEBIT
                    ? difference.add(posting.amount()) : difference.subtract(posting.amount());
        }
        if (difference.signum() != 0) {
            throw new UnbalancedEntryException("Débit et crédit diffèrent de " + difference);
        }
        return currency;
    }
}
