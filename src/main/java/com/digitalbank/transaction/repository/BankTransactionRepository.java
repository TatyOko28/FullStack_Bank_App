package com.digitalbank.transaction.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.enums.TransactionStatus;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, UUID> {

    /** Le bénéficiaire ne voit un virement qu'une fois exécuté. */
    @Query("""
            select t from BankTransaction t
            where t.sourceAccountId = :accountId
               or (t.destinationAccountId = :accountId
                   and t.status = com.digitalbank.transaction.enums.TransactionStatus.COMPLETED)
            order by t.createdAt desc""")
    Page<BankTransaction> history(UUID accountId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from BankTransaction t where t.id = :id")
    Optional<BankTransaction> lockById(UUID id);

    @Query("""
            select count(t) from BankTransaction t
            where t.sourceAccountId = :accountId and t.createdAt >= :since
              and t.type = com.digitalbank.transaction.enums.TransactionType.TRANSFER""")
    long countTransfersSince(UUID accountId, Instant since);

    boolean existsBySourceAccountIdAndDestinationAccountIdAndStatus(UUID source, UUID destination,
                                                                    TransactionStatus status);

    @Query("""
            select sum(t.amount) from BankTransaction t
            where t.cardId = :cardId and t.createdAt >= :since
              and t.status = com.digitalbank.transaction.enums.TransactionStatus.COMPLETED""")
    Optional<BigDecimal> cardSpendingSince(UUID cardId, Instant since);
}
