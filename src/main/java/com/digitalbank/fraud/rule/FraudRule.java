package com.digitalbank.fraud.rule;

import java.util.Optional;

import com.digitalbank.fraud.dto.FraudContext;
import com.digitalbank.fraud.dto.RuleHit;

/** Ajouter une règle = ajouter un composant qui implémente cette interface. */
public interface FraudRule {

    Optional<RuleHit> evaluate(FraudContext context);
}
