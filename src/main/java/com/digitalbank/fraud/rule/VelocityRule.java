package com.digitalbank.fraud.rule;

import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.config.BankProperties;
import com.digitalbank.fraud.dto.FraudContext;
import com.digitalbank.fraud.dto.RuleHit;

@Component
@RequiredArgsConstructor
public class VelocityRule implements FraudRule {

    private final BankProperties properties;

    @Override
    public Optional<RuleHit> evaluate(FraudContext context) {
        return context.recentTransfers() >= properties.fraud().velocityMaxTransfers()
                ? Optional.of(new RuleHit(50, "virements très rapprochés")) : Optional.empty();
    }
}
