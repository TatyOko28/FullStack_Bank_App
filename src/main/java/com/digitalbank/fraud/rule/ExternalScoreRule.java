package com.digitalbank.fraud.rule;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.digitalbank.fraud.dto.FraudContext;
import com.digitalbank.fraud.dto.RuleHit;

@Component
public class ExternalScoreRule implements FraudRule {

    @Override
    public Optional<RuleHit> evaluate(FraudContext context) {
        if (context.externalScore() >= 90) {
            return Optional.of(new RuleHit(90, "signalé par le service externe"));
        }
        if (context.externalScore() >= 60) {
            return Optional.of(new RuleHit(50, "risque externe élevé"));
        }
        return Optional.empty();
    }
}
