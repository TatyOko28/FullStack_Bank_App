package com.digitalbank.loan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.digitalbank.loan.repository.LoanRepository;

/**
 * Prélèvement quotidien. Peut tourner sur plusieurs instances : le verrou sur le prêt et le statut
 * de l'échéance empêchent tout double prélèvement.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoanCollectionJob {

    private final LoanRepository loans;
    private final LoanRepaymentService repayments;
    private final Clock clock;

    @Scheduled(cron = "${bank.loan.collection-cron}")
    public void collect() {
        List<UUID> due = loans.findLoanIdsWithDueInstallments(LocalDate.now(clock));
        for (UUID loanId : due) {
            try {
                repayments.collectDue(loanId);
            } catch (RuntimeException e) {
                log.error("Prélèvement impossible pour le prêt {}", loanId, e);
            }
        }
        log.info("Prélèvement des échéances : {} prêts examinés", due.size());
    }
}
