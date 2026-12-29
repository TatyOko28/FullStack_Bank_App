package com.digitalbank.ledger.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.digitalbank.ledger.entity.JournalEntry;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {
}
