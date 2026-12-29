package com.digitalbank.fraud.rule;

import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.config.BankProperties;
import com.digitalbank.fraud.dto.FraudContext;
import com.digitalbank.fraud.dto.RuleHit;

@Component
@RequiredArgsConstructor
public class HighAmountRule implements FraudRule {

    private final BankProperties properties;

    @Override
    public Optional<RuleHit> evaluate(FraudContext context) {
        if (context.ownAccount()) {
            return Optional.empty();
        }
        if (context.amount().compareTo(properties.fraud().veryHighAmount()) >= 0) {
            return Optional.of(new RuleHit(70, "montant très élevé"));
        }
        if (context.amount().compareTo(properties.fraud().highAmount()) >= 0) {
            return Optional.of(new RuleHit(50, "montant élevé"));
        }
        return Optional.empty();
    }
}
