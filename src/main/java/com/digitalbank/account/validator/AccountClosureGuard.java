package com.digitalbank.account.validator;

import com.digitalbank.account.entity.Account;

/** Permet aux autres modules (prêts, etc.) de s'opposer à la clôture d'un compte. */
public interface AccountClosureGuard {

    void checkClosable(Account account);
}
