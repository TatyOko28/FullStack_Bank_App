package com.digitalbank.loan.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.digitalbank.loan.entity.Loan;
import com.digitalbank.loan.enums.LoanStatus;

public interface LoanRepository extends JpaRepository<Loan, UUID> {

    List<Loan> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Page<Loan> findByStatusInOrderByCreatedAtDesc(Collection<LoanStatus> statuses, Pageable pageable);

    long countByUserIdAndStatus(UUID userId, LoanStatus status);

    boolean existsByAccountIdAndStatusIn(UUID accountId, Collection<LoanStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Loan l where l.id = :id")
    Optional<Loan> lockById(UUID id);

    @Query("""
            select distinct i.loan.id from LoanInstallment i
            where i.dueDate <= :today and i.status <> com.digitalbank.loan.enums.InstallmentStatus.PAID""")
    List<UUID> findLoanIdsWithDueInstallments(LocalDate today);
}
