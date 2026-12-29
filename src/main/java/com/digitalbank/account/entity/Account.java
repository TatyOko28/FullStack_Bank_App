package com.digitalbank.account.entity;

import java.math.BigDecimal;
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

import com.digitalbank.account.enums.AccountStatus;
import com.digitalbank.account.enums.AccountType;
import com.digitalbank.account.exception.InsufficientFundsException;
import com.digitalbank.common.entity.BaseEntity;
import com.digitalbank.common.enums.Currency;

@Entity
@Getter
@Table(name = "accounts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Account extends BaseEntity {

    @Column(name = "customer_id")
    private UUID customerId;
    @Column(name = "owner_user_id")
    private UUID ownerUserId;
    private String iban;
    @Enumerated(EnumType.STRING)
    private AccountType type;
    @Enumerated(EnumType.STRING)
    private Currency currency;
    @Enumerated(EnumType.STRING)
    private AccountStatus status;
    private BigDecimal balance;
    /** Fonds réservés pour des virements en cours de vérification. */
    @Column(name = "held_amount")
    private BigDecimal heldAmount;
    @Version
    private long version;

    public Account(UUID customerId, UUID ownerUserId, String iban, AccountType type, Currency currency) {
        this.customerId = customerId;
        this.ownerUserId = ownerUserId;
        this.iban = iban;
        this.type = type;
        this.currency = currency;
        this.status = AccountStatus.ACTIVE;
        this.balance = BigDecimal.ZERO.setScale(2);
        this.heldAmount = BigDecimal.ZERO.setScale(2);
    }

    public BigDecimal available() {
        return balance.subtract(heldAmount);
    }

    public void debit(BigDecimal amount) {
        requirePositive(amount);
        requireFunds(amount);
        balance = balance.subtract(amount);
    }

    public void credit(BigDecimal amount) {
        requirePositive(amount);
        balance = balance.add(amount);
    }

    public void hold(BigDecimal amount) {
        requirePositive(amount);
        requireFunds(amount);
        heldAmount = heldAmount.add(amount);
    }

    public void releaseHold(BigDecimal amount) {
        requirePositive(amount);
        if (heldAmount.compareTo(amount) < 0) {
            throw new IllegalStateException("Libération supérieure au montant réservé");
        }
        heldAmount = heldAmount.subtract(amount);
    }

    public void changeStatus(AccountStatus newStatus) {
        status = newStatus;
    }

    public boolean isOwnedBy(UUID userId) {
        return ownerUserId.equals(userId);
    }

    private void requireFunds(BigDecimal amount) {
        if (available().compareTo(amount) < 0) {
            throw new InsufficientFundsException();
        }
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
    }
}
