package com.digitalbank.auth.enums;

public enum Role {
    /** Client : uniquement ses propres données. */
    CUSTOMER,
    /** Conseiller : KYC, guichet, prêts, revue de fraude. */
    EMPLOYEE,
    /** Administrateur : tout le périmètre conseiller, plus utilisateurs, comptabilité et audit. */
    ADMIN
}
