package com.digitalbank.customer.repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.digitalbank.customer.entity.Customer;
import com.digitalbank.customer.enums.KycStatus;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByUserId(UUID userId);

    @Query("""
            select c from Customer c
            where c.kycStatus in :statuses
              and (lower(concat(c.firstName, ' ', c.lastName)) like :search or c.email like :search)
            order by c.createdAt desc""")
    Page<Customer> search(Collection<KycStatus> statuses, String search, Pageable pageable);
}
