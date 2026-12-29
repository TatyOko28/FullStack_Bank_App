package com.digitalbank.fraud.rule;

import java.math.BigDecimal;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.config.BankProperties;
import com.digitalbank.fraud.dto.FraudContext;
import com.digitalbank.fraud.dto.RuleHit;

@Component
@RequiredArgsConstructor
public class AccountDrainRule implements FraudRule {

    private static final BigDecimal THRESHOLD = new BigDecimal("0.90");

    private final BankProperties properties;

    @Override
    public Optional<RuleHit> evaluate(FraudContext context) {
        boolean drains = !context.ownAccount()
                && context.amount().compareTo(properties.fraud().newBeneficiaryAmount()) >= 0
                && context.amount().compareTo(context.availableBalance().multiply(THRESHOLD)) >= 0;
        return drains ? Optional.of(new RuleHit(20, "compte presque vidé")) : Optional.empty();
    }
}
