package com.digitalbank.fraud.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.config.BankProperties;
import com.digitalbank.fraud.dto.FraudAssessment;
import com.digitalbank.fraud.dto.FraudContext;
import com.digitalbank.fraud.dto.RuleHit;
import com.digitalbank.fraud.entity.FraudCase;
import com.digitalbank.fraud.enums.FraudCaseStatus;
import com.digitalbank.fraud.enums.FraudDecision;
import com.digitalbank.fraud.repository.FraudCaseRepository;
import com.digitalbank.fraud.rule.FraudRule;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.enums.TransactionStatus;
import com.digitalbank.transaction.repository.BankTransactionRepository;

@Service
@RequiredArgsConstructor
public class FraudService {

    private final List<FraudRule> rules;
    private final BankTransactionRepository transactions;
    private final FraudCaseRepository cases;
    private final BankProperties properties;
    private final MeterRegistry metrics;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public FraudAssessment assess(Account source, Account destination, BigDecimal amount, int externalScore) {
        Instant since = clock.instant().minus(properties.fraud().velocityWindow());
        return evaluate(new FraudContext(amount, source.available(),
                transactions.countTransfersSince(source.getId(), since),
                transactions.existsBySourceAccountIdAndDestinationAccountIdAndStatus(source.getId(),
                        destination.getId(), TransactionStatus.COMPLETED),
                source.getOwnerUserId().equals(destination.getOwnerUserId()), externalScore));
    }

    public FraudAssessment evaluate(FraudContext context) {
        List<RuleHit> hits = rules.stream().flatMap(rule -> rule.evaluate(context).stream()).toList();
        int score = Math.min(100, hits.stream().mapToInt(RuleHit::points).sum());
        FraudDecision decision = score >= properties.fraud().blockScore() ? FraudDecision.BLOCK
                : score >= properties.fraud().reviewScore() ? FraudDecision.REVIEW : FraudDecision.ALLOW;
        return new FraudAssessment(decision, score, hits.stream().map(RuleHit::reason).toList());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void openCase(BankTransaction transaction, FraudAssessment assessment) {
        cases.save(new FraudCase(transaction.getId(), assessment.score(), String.join(", ", assessment.reasons()),
                assessment.decision() == FraudDecision.BLOCK ? FraudCaseStatus.AUTO_BLOCKED : FraudCaseStatus.OPEN));
        metrics.counter("bank.fraud.cases", "decision", assessment.decision().name()).increment();
    }
}
