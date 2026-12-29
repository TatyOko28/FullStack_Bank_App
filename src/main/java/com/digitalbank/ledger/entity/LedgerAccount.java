package com.digitalbank.ledger.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.digitalbank.common.entity.BaseEntity;
import com.digitalbank.common.enums.Currency;
import com.digitalbank.ledger.enums.LedgerAccountType;

@Entity
@Getter
@Table(name = "ledger_accounts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerAccount extends BaseEntity {

    private String code;
    private String name;
    @Enumerated(EnumType.STRING)
    private LedgerAccountType type;
    @Enumerated(EnumType.STRING)
    private Currency currency;
    /** Renseigné uniquement pour les comptes de clients. */
    @Column(name = "account_id")
    private UUID accountId;

    public LedgerAccount(String code, String name, LedgerAccountType type, Currency currency, UUID accountId) {
        this.code = code;
        this.name = name;
        this.type = type;
        this.currency = currency;
        this.accountId = accountId;
    }
}
