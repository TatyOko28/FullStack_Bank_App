package com.digitalbank.fraud;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.digitalbank.config.BankProperties;
import com.digitalbank.fraud.dto.FraudAssessment;
import com.digitalbank.fraud.dto.FraudContext;
import com.digitalbank.fraud.enums.FraudDecision;
import com.digitalbank.fraud.rule.AccountDrainRule;
import com.digitalbank.fraud.rule.ExternalScoreRule;
import com.digitalbank.fraud.rule.HighAmountRule;
import com.digitalbank.fraud.rule.NewBeneficiaryRule;
import com.digitalbank.fraud.rule.VelocityRule;
import com.digitalbank.fraud.service.FraudService;
import com.digitalbank.support.TestProperties;

class FraudServiceTest {

    private final BankProperties properties = TestProperties.create();
    private final FraudService service = new FraudService(List.of(new HighAmountRule(properties),
            new VelocityRule(properties), new NewBeneficiaryRule(properties), new AccountDrainRule(properties),
            new ExternalScoreRule()), null, null, properties, null, null);

    @ParameterizedTest(name = "{0} sur {1}, {2} récents, connu={3}, interne={4}, externe={5} -> {6}")
    @CsvSource({
            "50,     1000,  0, false, false, 0,  ALLOW",
            "1500,   9000,  0, false, false, 0,  ALLOW",
            "1500,   1600,  0, false, false, 0,  ALLOW",
            "6000,   90000, 0, true,  false, 0,  REVIEW",
            "50,     1000,  5, true,  false, 0,  REVIEW",
            "6000,   6100,  0, false, false, 0,  BLOCK",
            "25000,  90000, 0, false, false, 0,  BLOCK",
            "25000,  26000, 0, false, true,  0,  ALLOW",
            "50,     1000,  0, true,  false, 60, REVIEW",
            "50,     1000,  0, true,  false, 95, BLOCK"})
    void decides(BigDecimal amount, BigDecimal balance, long recent, boolean known, boolean own, int external,
                 FraudDecision expected) {
        FraudAssessment result = service.evaluate(new FraudContext(amount, balance, recent, known, own, external));

        assertThat(result.decision()).isEqualTo(expected);
        assertThat(result.score()).isBetween(0, 100);
    }

    @Test
    void explainsItsDecision() {
        FraudAssessment result = service.evaluate(new FraudContext(new BigDecimal("6000"), new BigDecimal("6100"), 0,
                false, false, 0));

        assertThat(result.score()).isEqualTo(90);
        assertThat(result.reasons()).containsExactly("montant élevé", "nouveau bénéficiaire", "compte presque vidé");
    }
}
