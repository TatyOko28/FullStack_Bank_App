package com.digitalbank.card.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import com.digitalbank.card.enums.CardStatus;
import com.digitalbank.card.enums.CardType;
import com.digitalbank.card.exception.CardNotUsableException;
import com.digitalbank.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "cards")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Card extends BaseEntity {

    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "account_id")
    private UUID accountId;
    @Enumerated(EnumType.STRING)
    private CardType type;
    @Column(name = "holder_name")
    private String holderName;
    private String last4;
    @Column(name = "pan_hmac")
    private String panHmac;
    @Column(name = "expires_on")
    private LocalDate expiresOn;
    @Column(name = "daily_limit")
    private BigDecimal dailyLimit;
    @Enumerated(EnumType.STRING)
    private CardStatus status;
    @Version
    private long version;

    public Card(Account account, CardType type, String holderName, String last4, String panHmac, LocalDate expiresOn,
                BigDecimal dailyLimit) {
        this.userId = account.getOwnerUserId();
        this.accountId = account.getId();
        this.type = type;
        this.holderName = holderName;
        this.last4 = last4;
        this.panHmac = panHmac;
        this.expiresOn = expiresOn;
        this.dailyLimit = dailyLimit;
        this.status = CardStatus.ACTIVE;
    }

    public void changeStatus(CardStatus newStatus) {
        if (status == CardStatus.BLOCKED) {
            throw new CardNotUsableException("Une carte mise en opposition ne peut plus être modifiée");
        }
        status = newStatus;
    }

    public void changeDailyLimit(BigDecimal limit) {
        dailyLimit = limit;
    }
}
