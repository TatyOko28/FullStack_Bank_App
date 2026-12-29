package com.digitalbank.common.idempotency;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.digitalbank.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "idempotency_keys")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyKey extends BaseEntity {

    @Column(name = "user_id")
    private UUID userId;
    private String operation;
    @Column(name = "idempotency_key")
    private String clientKey;
    @Column(name = "request_hash")
    private String requestHash;
    @Column(name = "resource_id")
    private UUID resourceId;
}
