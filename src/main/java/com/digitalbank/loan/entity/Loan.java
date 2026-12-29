package com.digitalbank.loan.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.digitalbank.account.entity.Account;
import com.digitalbank.common.entity.BaseEntity;
import com.digitalbank.common.enums.Currency;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.common.util.References;
import com.digitalbank.loan.dto.ScheduledInstallment;
import com.digitalbank.loan.enums.InstallmentStatus;
import com.digitalbank.loan.enums.LoanProduct;
import com.digitalbank.loan.enums.LoanStatus;

@Entity
@Getter
@Table(name = "loans")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Loan extends BaseEntity {

    private String reference;
    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "account_id")
    private UUID accountId;
    @Enumerated(EnumType.STRING)
    private LoanProduct product;
    private BigDecimal principal;
    @Enumerated(EnumType.STRING)
    private Currency currency;
    @Column(name = "annual_rate")
    private BigDecimal annualRate;
    @Column(name = "term_months")
    private int termMonths;
    @Column(name = "monthly_payment")
    private BigDecimal monthlyPayment;
    @Column(name = "outstanding_principal")
    private BigDecimal outstandingPrincipal;
    @Enumerated(EnumType.STRING)
    private LoanStatus status;
    private String purpose;
    @Column(name = "decided_by")
    private UUID decidedBy;
    @Column(name = "decided_at")
    private Instant decidedAt;
    @Column(name = "rejection_reason")
    private String rejectionReason;
    @Version
    private long version;
    @OneToMany(mappedBy = "loan", cascade = CascadeType.PERSIST)
    @OrderBy("number")
    private List<LoanInstallment> installments = new ArrayList<>();

    public Loan(Account account, LoanProduct product, BigDecimal principal, int termMonths, BigDecimal monthlyPayment,
                String purpose) {
        this.reference = References.next("PRET");
        this.userId = account.getOwnerUserId();
        this.accountId = account.getId();
        this.product = product;
        this.principal = principal;
        this.currency = account.getCurrency();
        this.annualRate = product.getAnnualRate();
        this.termMonths = termMonths;
        this.monthlyPayment = monthlyPayment;
        this.outstandingPrincipal = BigDecimal.ZERO;
        this.status = LoanStatus.PENDING;
        this.purpose = purpose;
    }

    public void approve(UUID employee, List<ScheduledInstallment> schedule, Instant now) {
        requirePending();
        status = LoanStatus.ACTIVE;
        decidedBy = employee;
        decidedAt = now;
        outstandingPrincipal = principal;
        schedule.forEach(line -> installments.add(new LoanInstallment(this, line)));
    }

    public void reject(UUID employee, String reason, Instant now) {
        requirePending();
        status = LoanStatus.REJECTED;
        decidedBy = employee;
        decidedAt = now;
        rejectionReason = reason;
    }

    /** Première échéance non réglée : on rembourse toujours dans l'ordre. */
    public Optional<LoanInstallment> nextInstallment() {
        return installments.stream().filter(i -> i.getStatus() != InstallmentStatus.PAID).findFirst();
    }

    public void installmentPaid(LoanInstallment installment, UUID transactionId, Instant now) {
        installment.paid(transactionId, now);
        outstandingPrincipal = outstandingPrincipal.subtract(installment.getPrincipal());
        if (nextInstallment().isEmpty()) {
            status = LoanStatus.PAID_OFF;
        }
    }

    private void requirePending() {
        if (status != LoanStatus.PENDING) {
            throw new BusinessRuleException("ALREADY_PROCESSED", "Cette demande a déjà été traitée");
        }
    }
}
