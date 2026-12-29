package com.digitalbank.transaction.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.digitalbank.account.entity.Account;
import com.digitalbank.common.entity.BaseEntity;
import com.digitalbank.common.enums.Currency;
import com.digitalbank.common.util.References;
import com.digitalbank.transaction.enums.TransactionStatus;
import com.digitalbank.transaction.enums.TransactionType;

@Entity
@Getter
@Table(name = "bank_transactions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BankTransaction extends BaseEntity {

    private String reference;
    @Enumerated(EnumType.STRING)
    private TransactionType type;
    @Enumerated(EnumType.STRING)
    private TransactionStatus status;
    @Column(name = "source_account_id")
    private UUID sourceAccountId;
    @Column(name = "source_iban")
    private String sourceIban;
    @Column(name = "destination_account_id")
    private UUID destinationAccountId;
    @Column(name = "destination_iban")
    private String destinationIban;
    @Column(name = "card_id")
    private UUID cardId;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private Currency currency;
    private String description;
    @Column(name = "failure_reason")
    private String failureReason;
    @Column(name = "initiated_by")
    private UUID initiatedBy;
    @Column(name = "journal_entry_id")
    private UUID journalEntryId;
    @Column(name = "completed_at")
    private Instant completedAt;
    @Version
    private long version;

    /** @param source ou {@code destination} peut être nul, jamais les deux */
    public BankTransaction(TransactionType type, Account source, Account destination, BigDecimal amount,
                           String description, UUID initiatedBy) {
        this.reference = References.next("TRX");
        this.type = type;
        if (source != null) {
            this.sourceAccountId = source.getId();
            this.sourceIban = source.getIban();
        }
        if (destination != null) {
            this.destinationAccountId = destination.getId();
            this.destinationIban = destination.getIban();
        }
        this.amount = amount;
        this.currency = (source != null ? source : destination).getCurrency();
        this.description = description;
        this.initiatedBy = initiatedBy;
    }

    public void paidWithCard(UUID card) {
        cardId = card;
    }

    public void complete(UUID entryId, Instant now) {
        status = TransactionStatus.COMPLETED;
        journalEntryId = entryId;
        completedAt = now;
    }

    public void sendToReview() {
        status = TransactionStatus.PENDING_REVIEW;
    }

    public void reject(String reason) {
        status = TransactionStatus.REJECTED;
        failureReason = reason;
    }
}
