package com.digitalbank.fraud.repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.digitalbank.fraud.entity.FraudCase;
import com.digitalbank.fraud.enums.FraudCaseStatus;

public interface FraudCaseRepository extends JpaRepository<FraudCase, UUID> {

    Page<FraudCase> findByStatusInOrderByCreatedAtDesc(Collection<FraudCaseStatus> statuses, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from FraudCase c where c.id = :id")
    Optional<FraudCase> lockById(UUID id);
}
