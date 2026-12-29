package com.digitalbank.loan.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.enums.AccountStatus;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.validator.AccountValidator;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.service.OutboxService;
import com.digitalbank.loan.entity.Loan;
import com.digitalbank.loan.entity.LoanInstallment;
import com.digitalbank.loan.enums.InstallmentStatus;
import com.digitalbank.loan.enums.LoanStatus;
import com.digitalbank.loan.repository.LoanRepository;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.service.MoneyMovementService;

/** Règle les échéances. Ordre de verrouillage constant : prêt, puis compte. */
@Service
@RequiredArgsConstructor
public class LoanRepaymentService {

    private final LoanRepository loans;
    private final AccountRepository accounts;
    private final AccountValidator accountValidator;
    private final MoneyMovementService movements;
    private final OutboxService outbox;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void pay(Loan loan, LoanInstallment installment, UUID initiatedBy) {
        Account account = accounts.lockOne(loan.getAccountId());
        accountValidator.requireDebitable(account);
        BankTransaction payment = movements.repayLoan(account, installment.getPrincipal(), installment.getInterest(),
                "Échéance " + installment.getNumber() + "/" + loan.getTermMonths() + " " + loan.getReference(),
                initiatedBy);
        loan.installmentPaid(installment, payment.getId(), clock.instant());
        outbox.publish(EventType.LOAN_INSTALLMENT_PAID, loan.getId(), loan.getUserId(),
                eventData(loan, installment.total()));
        if (loan.getStatus() == LoanStatus.PAID_OFF) {
            outbox.publish(EventType.LOAN_PAID_OFF, loan.getId(), loan.getUserId(),
                    eventData(loan, loan.getPrincipal()));
        }
    }

    /** Prélève toutes les échéances arrivées à terme pour un prêt ; s'arrête à la première impossible. */
    @Transactional
    public void collectDue(UUID loanId) {
        Loan loan = loans.lockById(loanId).orElseThrow();
        LocalDate today = LocalDate.now(clock);
        while (loan.getStatus() == LoanStatus.ACTIVE) {
            LoanInstallment next = loan.nextInstallment().orElseThrow();
            if (next.getDueDate().isAfter(today)) {
                return;
            }
            Account account = accounts.lockOne(loan.getAccountId());
            if (account.getStatus() != AccountStatus.ACTIVE || account.available().compareTo(next.total()) < 0) {
                if (next.getStatus() != InstallmentStatus.OVERDUE) {
                    next.overdue();
                    outbox.publish(EventType.LOAN_INSTALLMENT_OVERDUE, loan.getId(), loan.getUserId(),
                            eventData(loan, next.total()));
                }
                return;
            }
            pay(loan, next, loan.getUserId());
        }
    }

    static Map<String, String> eventData(Loan loan, BigDecimal amount) {
        return Map.of("reference", loan.getReference(), "amount", amount.toPlainString(),
                "currency", loan.getCurrency().name());
    }
}
