package com.digitalbank.ledger.exception;

/** Erreur de programmation, jamais une erreur du client : elle annule toute la transaction. */
public class UnbalancedEntryException extends RuntimeException {

    public UnbalancedEntryException(String message) {
        super(message);
    }
}
