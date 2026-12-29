package com.digitalbank.loan.validator;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.config.BankProperties;
import com.digitalbank.loan.enums.LoanProduct;
import com.digitalbank.loan.enums.LoanStatus;
import com.digitalbank.loan.exception.LoanNotEligibleException;
import com.digitalbank.loan.repository.LoanRepository;

@Component
@RequiredArgsConstructor
public class LoanValidator {

    private static final int MAX_PENDING = 3;

    private final BankProperties properties;
    private final LoanRepository loans;

    public void validateTerms(LoanProduct product, BigDecimal amount, int termMonths) {
        if (amount.compareTo(properties.loan().minAmount()) < 0 || amount.compareTo(product.getMaxAmount()) > 0) {
            throw new LoanNotEligibleException("Le montant doit être compris entre "
                    + properties.loan().minAmount() + " et " + product.getMaxAmount());
        }
        if (termMonths > product.getMaxTermMonths()) {
            throw new LoanNotEligibleException("Durée maximale : " + product.getMaxTermMonths() + " mois");
        }
    }

    public void validatePendingLimit(UUID userId) {
        if (loans.countByUserIdAndStatus(userId, LoanStatus.PENDING) >= MAX_PENDING) {
            throw new LoanNotEligibleException("Vous avez déjà " + MAX_PENDING + " demandes en attente");
        }
    }
}
