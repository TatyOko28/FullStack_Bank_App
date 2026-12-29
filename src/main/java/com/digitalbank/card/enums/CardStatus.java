package com.digitalbank.card.enums;

public enum CardStatus {
    ACTIVE,
    /** Suspension réversible par le client. */
    FROZEN,
    /** Opposition définitive. */
    BLOCKED
}
