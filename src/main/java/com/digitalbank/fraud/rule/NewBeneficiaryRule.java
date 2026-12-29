package com.digitalbank.fraud.rule;

import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.config.BankProperties;
import com.digitalbank.fraud.dto.FraudContext;
import com.digitalbank.fraud.dto.RuleHit;

@Component
@RequiredArgsConstructor
public class NewBeneficiaryRule implements FraudRule {

    private final BankProperties properties;

    @Override
    public Optional<RuleHit> evaluate(FraudContext context) {
        boolean suspicious = !context.ownAccount() && !context.knownBeneficiary()
                && context.amount().compareTo(properties.fraud().newBeneficiaryAmount()) >= 0;
        return suspicious ? Optional.of(new RuleHit(20, "nouveau bénéficiaire")) : Optional.empty();
    }
}
