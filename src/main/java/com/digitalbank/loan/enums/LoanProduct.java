package com.digitalbank.loan.enums;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Conditions commerciales par produit. */
@Getter
@RequiredArgsConstructor
public enum LoanProduct {
    PERSONAL(new BigDecimal("6.500"), new BigDecimal("75000"), 84),
    AUTO(new BigDecimal("4.200"), new BigDecimal("100000"), 84),
    MORTGAGE(new BigDecimal("3.400"), new BigDecimal("1000000"), 300);

    private final BigDecimal annualRate;
    private final BigDecimal maxAmount;
    private final int maxTermMonths;
}
