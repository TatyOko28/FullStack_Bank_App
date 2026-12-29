package com.digitalbank.account.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.digitalbank.account.entity.Account;
import com.digitalbank.common.exception.ResourceNotFoundException;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    /**
     * Verrouille les comptes toujours dans le même ordre : deux virements croisés ne peuvent pas s'interbloquer.
     * À appeler avant tout autre chargement de ces comptes dans la transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id in :ids order by a.id")
    List<Account> lockAll(Collection<UUID> ids);

    default Account lockOne(UUID id) {
        return lockAll(List.of(id)).stream().findFirst().orElseThrow(() -> new ResourceNotFoundException("Compte"));
    }

    @Query("select a.id from Account a where a.iban = :iban")
    Optional<UUID> findIdByIban(String iban);

    List<Account> findByOwnerUserIdOrderByCreatedAt(UUID ownerUserId);

    List<Account> findByCustomerIdOrderByCreatedAt(UUID customerId);

    @Query("select count(a) from Account a where a.ownerUserId = :userId and a.status <> com.digitalbank.account.enums.AccountStatus.CLOSED")
    long countOpen(UUID userId);

    @Query(nativeQuery = true, value = "SELECT nextval('account_number_seq')")
    long nextAccountNumber();
}
