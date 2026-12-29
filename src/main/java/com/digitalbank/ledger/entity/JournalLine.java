package com.digitalbank.ledger.entity;

import java.math.BigDecimal;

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
import com.digitalbank.ledger.enums.EntryDirection;

@Entity
@Getter
@Table(name = "journal_lines")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JournalLine extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "journal_entry_id")
    private JournalEntry entry;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ledger_account_id")
    private LedgerAccount ledgerAccount;
    @Enumerated(EnumType.STRING)
    private EntryDirection direction;
    private BigDecimal amount;

    JournalLine(JournalEntry entry, LedgerAccount ledgerAccount, EntryDirection direction, BigDecimal amount) {
        this.entry = entry;
        this.ledgerAccount = ledgerAccount;
        this.direction = direction;
        this.amount = amount;
    }
}
