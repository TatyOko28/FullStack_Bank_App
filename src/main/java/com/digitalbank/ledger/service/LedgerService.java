package com.digitalbank.ledger.service;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.common.enums.Currency;
import com.digitalbank.ledger.dto.Posting;
import com.digitalbank.ledger.entity.JournalEntry;
import com.digitalbank.ledger.entity.LedgerAccount;
import com.digitalbank.ledger.enums.LedgerAccountType;
import com.digitalbank.ledger.enums.SystemAccount;
import com.digitalbank.ledger.repository.JournalEntryRepository;
import com.digitalbank.ledger.repository.LedgerAccountRepository;
import com.digitalbank.ledger.validator.PostingValidator;

/** Seul composant autorisé à écrire dans le journal comptable. */
@Service
@RequiredArgsConstructor
public class LedgerService {

    private final LedgerAccountRepository ledgerAccounts;
    private final JournalEntryRepository entries;
    private final PostingValidator validator;

    /** Pour la banque, le dépôt d'un client est une dette : le compte est donc au passif. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void openCustomerAccount(Account account) {
        ledgerAccounts.save(new LedgerAccount("CUSTOMER-" + account.getIban(), "Compte client " + account.getIban(),
                LedgerAccountType.LIABILITY, account.getCurrency(), account.getId()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public JournalEntry post(String reference, String description, List<Posting> postings) {
        JournalEntry entry = new JournalEntry(reference, description, validator.validate(postings));
        postings.forEach(p -> entry.addLine(p.account(), p.direction(), p.amount()));
        return entries.save(entry);
    }

    public LedgerAccount customer(Account account) {
        return ledgerAccounts.findByAccountId(account.getId())
                .orElseThrow(() -> new IllegalStateException("Compte comptable absent pour " + account.getIban()));
    }

    public LedgerAccount system(SystemAccount account, Currency currency) {
        return ledgerAccounts.findByCode(account.code(currency))
                .orElseThrow(() -> new IllegalStateException("Compte système absent : " + account.code(currency)));
    }
}
