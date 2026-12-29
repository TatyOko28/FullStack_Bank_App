package com.digitalbank.transaction.validator;

import java.math.BigDecimal;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.exception.InsufficientFundsException;
import com.digitalbank.account.validator.AccountValidator;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.transaction.exception.InvalidTransferException;

@Component
@RequiredArgsConstructor
public class TransferValidator {

    private final AccountValidator accountValidator;

    public void validate(CurrentUser user, Account source, Account destination, BigDecimal amount) {
        accountValidator.requireOwner(source, user);
        accountValidator.requireDebitable(source);
        accountValidator.requireCreditable(destination);
        if (source.getCurrency() != destination.getCurrency()) {
            throw new InvalidTransferException("CURRENCY_MISMATCH", "Les deux comptes doivent avoir la même devise");
        }
        if (source.available().compareTo(amount) < 0) {
            throw new InsufficientFundsException();
        }
    }
}
