package com.digitalbank.fraud.entity;

import java.time.Instant;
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
import com.digitalbank.fraud.enums.FraudCaseStatus;

@Entity
@Getter
@Table(name = "fraud_cases")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FraudCase extends BaseEntity {

    @Column(name = "transaction_id")
    private UUID transactionId;
    private int score;
    private String reasons;
    @Enumerated(EnumType.STRING)
    private FraudCaseStatus status;
    @Column(name = "reviewed_by")
    private UUID reviewedBy;
    @Column(name = "reviewed_at")
    private Instant reviewedAt;
    private String comment;

    public FraudCase(UUID transactionId, int score, String reasons, FraudCaseStatus status) {
        this.transactionId = transactionId;
        this.score = score;
        this.reasons = reasons;
        this.status = status;
    }

    public void decide(boolean approved, UUID reviewer, String reviewComment, Instant now) {
        status = approved ? FraudCaseStatus.APPROVED : FraudCaseStatus.REJECTED;
        reviewedBy = reviewer;
        reviewedAt = now;
        comment = reviewComment;
    }
}
