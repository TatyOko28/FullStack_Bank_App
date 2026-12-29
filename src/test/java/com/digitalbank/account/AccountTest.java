package com.digitalbank.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.enums.AccountType;
import com.digitalbank.account.exception.InsufficientFundsException;
import com.digitalbank.common.enums.Currency;

class AccountTest {

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account(UUID.randomUUID(), UUID.randomUUID(), "FR00", AccountType.CHECKING, Currency.EUR);
        account.credit(new BigDecimal("100.00"));
    }

    @Test
    void refusesOverdraft() {
        assertThatThrownBy(() -> account.debit(new BigDecimal("100.01"))).isInstanceOf(InsufficientFundsException.class);
        assertThat(account.getBalance()).isEqualByComparingTo("100");
    }

    @Test
    void heldFundsCannotBeSpentTwice() {
        account.hold(new BigDecimal("80"));

        assertThat(account.available()).isEqualByComparingTo("20");
        assertThatThrownBy(() -> account.debit(new BigDecimal("30"))).isInstanceOf(InsufficientFundsException.class);

        account.releaseHold(new BigDecimal("80"));
        account.debit(new BigDecimal("100"));
        assertThat(account.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void refusesNonPositiveAmounts() {
        assertThatThrownBy(() -> account.credit(BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> account.debit(new BigDecimal("-5"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> account.releaseHold(BigDecimal.ONE)).isInstanceOf(IllegalStateException.class);
    }
}
