package com.digitalbank.ledger.entity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.digitalbank.common.entity.BaseEntity;
import com.digitalbank.common.enums.Currency;
import com.digitalbank.ledger.enums.EntryDirection;

@Entity
@Getter
@Table(name = "journal_entries")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JournalEntry extends BaseEntity {

    private String reference;
    private String description;
    @Enumerated(EnumType.STRING)
    private Currency currency;
    @OneToMany(mappedBy = "entry", cascade = CascadeType.PERSIST)
    private List<JournalLine> lines = new ArrayList<>();

    public JournalEntry(String reference, String description, Currency currency) {
        this.reference = reference;
        this.description = description;
        this.currency = currency;
    }

    public void addLine(LedgerAccount account, EntryDirection direction, BigDecimal amount) {
        lines.add(new JournalLine(this, account, direction, amount));
    }
}
