package com.digitalbank.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.digitalbank.common.enums.Currency;
import com.digitalbank.ledger.dto.Posting;
import com.digitalbank.ledger.entity.LedgerAccount;
import com.digitalbank.ledger.enums.LedgerAccountType;
import com.digitalbank.ledger.exception.UnbalancedEntryException;
import com.digitalbank.ledger.validator.PostingValidator;

class PostingValidatorTest {

    private final PostingValidator validator = new PostingValidator();
    private final LedgerAccount cash = account(LedgerAccountType.ASSET, Currency.EUR);
    private final LedgerAccount customer = account(LedgerAccountType.LIABILITY, Currency.EUR);

    @Test
    void acceptsBalancedEntry() {
        assertThat(validator.validate(List.of(Posting.debit(cash, new BigDecimal("12.50")),
                Posting.credit(customer, new BigDecimal("10")), Posting.credit(customer, new BigDecimal("2.50")))))
                .isEqualTo(Currency.EUR);
    }

    @Test
    void rejectsUnbalancedEntry() {
        assertThatThrownBy(() -> validator.validate(List.of(Posting.debit(cash, BigDecimal.TEN),
                Posting.credit(customer, BigDecimal.ONE)))).isInstanceOf(UnbalancedEntryException.class);
    }

    @Test
    void rejectsSingleLineNegativeAmountAndMixedCurrencies() {
        LedgerAccount dollars = account(LedgerAccountType.LIABILITY, Currency.USD);
        assertThatThrownBy(() -> validator.validate(List.of(Posting.debit(cash, BigDecimal.TEN))))
                .isInstanceOf(UnbalancedEntryException.class);
        assertThatThrownBy(() -> validator.validate(List.of(Posting.debit(cash, new BigDecimal("-1")),
                Posting.credit(customer, new BigDecimal("-1"))))).isInstanceOf(UnbalancedEntryException.class);
        assertThatThrownBy(() -> validator.validate(List.of(Posting.debit(cash, BigDecimal.TEN),
                Posting.credit(dollars, BigDecimal.TEN)))).isInstanceOf(UnbalancedEntryException.class);
    }

    private static LedgerAccount account(LedgerAccountType type, Currency currency) {
        return new LedgerAccount("CODE", "Nom", type, currency, null);
    }
}
