package com.digitalbank.account.validator;

import org.springframework.stereotype.Component;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.enums.AccountStatus;
import com.digitalbank.account.exception.AccountNotOperationalException;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.security.CurrentUser;

@Component
public class AccountValidator {

    /** Un compte d'autrui répond « introuvable » : son existence n'est pas révélée. */
    public void requireOwner(Account account, CurrentUser user) {
        if (!account.isOwnedBy(user.id())) {
            throw new ResourceNotFoundException("Compte");
        }
    }

    public void requireDebitable(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotOperationalException("Ce compte est gelé ou clôturé");
        }
    }

    public void requireCreditable(Account account) {
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new AccountNotOperationalException("Le compte bénéficiaire est clôturé");
        }
    }
}
