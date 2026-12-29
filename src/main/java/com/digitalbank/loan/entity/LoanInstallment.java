package com.digitalbank.loan.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.digitalbank.common.entity.BaseEntity;
import com.digitalbank.loan.dto.ScheduledInstallment;
import com.digitalbank.loan.enums.InstallmentStatus;

@Entity
@Getter
@Table(name = "loan_installments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoanInstallment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_id")
    private Loan loan;
    private int number;
    @Column(name = "due_date")
    private LocalDate dueDate;
    private BigDecimal principal;
    private BigDecimal interest;
    @Enumerated(EnumType.STRING)
    private InstallmentStatus status;
    @Column(name = "paid_at")
    private Instant paidAt;
    @Column(name = "transaction_id")
    private UUID transactionId;

    LoanInstallment(Loan loan, ScheduledInstallment line) {
        this.loan = loan;
        this.number = line.number();
        this.dueDate = line.dueDate();
        this.principal = line.principal();
        this.interest = line.interest();
        this.status = InstallmentStatus.PENDING;
    }

    public BigDecimal total() {
        return principal.add(interest);
    }

    public void overdue() {
        status = InstallmentStatus.OVERDUE;
    }

    void paid(UUID transaction, Instant now) {
        status = InstallmentStatus.PAID;
        transactionId = transaction;
        paidAt = now;
    }
}
