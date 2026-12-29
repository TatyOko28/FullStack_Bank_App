package com.digitalbank.loan.validator;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.validator.AccountClosureGuard;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.loan.enums.LoanStatus;
import com.digitalbank.loan.repository.LoanRepository;

@Component
@RequiredArgsConstructor
public class ActiveLoanClosureGuard implements AccountClosureGuard {

    private final LoanRepository loans;

    @Override
    public void checkClosable(Account account) {
        if (loans.existsByAccountIdAndStatusIn(account.getId(), List.of(LoanStatus.PENDING, LoanStatus.ACTIVE))) {
            throw new BusinessRuleException("ACTIVE_LOAN", "Un prêt en cours est rattaché à ce compte");
        }
    }
}
