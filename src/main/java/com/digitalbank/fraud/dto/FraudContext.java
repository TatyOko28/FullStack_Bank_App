package com.digitalbank.fraud.dto;

import java.math.BigDecimal;

/** Éléments connus au moment du virement, comptes déjà verrouillés. */
public record FraudContext(BigDecimal amount, BigDecimal availableBalance, long recentTransfers,
                           boolean knownBeneficiary, boolean ownAccount, int externalScore) {
}
