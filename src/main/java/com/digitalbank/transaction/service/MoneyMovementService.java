package com.digitalbank.transaction.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.ledger.dto.Posting;
import com.digitalbank.ledger.entity.JournalEntry;
import com.digitalbank.ledger.enums.SystemAccount;
import com.digitalbank.ledger.service.LedgerService;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.enums.TransactionType;
import com.digitalbank.transaction.repository.BankTransactionRepository;

/**
 * Applique un mouvement d'argent : soldes, écriture en partie double et transaction, ensemble ou pas du tout.
 * Les comptes reçus doivent déjà être verrouillés par {@link AccountRepository#lockAll}.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class MoneyMovementService {

    private final BankTransactionRepository transactions;
    private final LedgerService ledger;
    private final Clock clock;

    public BankTransaction deposit(Account account, BigDecimal amount, String description, UUID initiatedBy) {
        account.credit(amount);
        return complete(new BankTransaction(TransactionType.DEPOSIT, null, account, amount, description, initiatedBy),
                List.of(Posting.debit(ledger.system(SystemAccount.CASH, account.getCurrency()), amount),
                        Posting.credit(ledger.customer(account), amount)));
    }

    public BankTransaction withdraw(Account account, BigDecimal amount, String description, UUID initiatedBy) {
        account.debit(amount);
        return complete(new BankTransaction(TransactionType.WITHDRAWAL, account, null, amount, description, initiatedBy),
                List.of(Posting.debit(ledger.customer(account), amount),
                        Posting.credit(ledger.system(SystemAccount.CASH, account.getCurrency()), amount)));
    }

    public BankTransaction settleTransfer(BankTransaction transfer, Account source, Account destination) {
        BigDecimal amount = transfer.getAmount();
        source.debit(amount);
        destination.credit(amount);
        return complete(transfer, List.of(Posting.debit(ledger.customer(source), amount),
                Posting.credit(ledger.customer(destination), amount)));
    }

    public BankTransaction disburseLoan(Account account, BigDecimal amount, String loanReference, UUID initiatedBy) {
        account.credit(amount);
        return complete(new BankTransaction(TransactionType.LOAN_DISBURSEMENT, null, account, amount,
                        "Versement du prêt " + loanReference, initiatedBy),
                List.of(Posting.debit(ledger.system(SystemAccount.LOANS_RECEIVABLE, account.getCurrency()), amount),
                        Posting.credit(ledger.customer(account), amount)));
    }

    public BankTransaction repayLoan(Account account, BigDecimal principal, BigDecimal interest, String description,
                                     UUID initiatedBy) {
        BigDecimal total = principal.add(interest);
        account.debit(total);
        List<Posting> postings = new ArrayList<>();
        postings.add(Posting.debit(ledger.customer(account), total));
        if (principal.signum() > 0) {
            postings.add(Posting.credit(ledger.system(SystemAccount.LOANS_RECEIVABLE, account.getCurrency()), principal));
        }
        if (interest.signum() > 0) {
            postings.add(Posting.credit(ledger.system(SystemAccount.INTEREST_INCOME, account.getCurrency()), interest));
        }
        return complete(new BankTransaction(TransactionType.LOAN_REPAYMENT, account, null, total, description,
                initiatedBy), postings);
    }

    public BankTransaction payByCard(Account account, UUID cardId, BigDecimal amount, String merchant, UUID initiatedBy) {
        account.debit(amount);
        BankTransaction payment = new BankTransaction(TransactionType.CARD_PAYMENT, account, null, amount, merchant,
                initiatedBy);
        payment.paidWithCard(cardId);
        return complete(payment, List.of(Posting.debit(ledger.customer(account), amount),
                Posting.credit(ledger.system(SystemAccount.CARD_SETTLEMENT, account.getCurrency()), amount)));
    }

    private BankTransaction complete(BankTransaction transaction, List<Posting> postings) {
        JournalEntry entry = ledger.post(transaction.getReference(), transaction.getDescription(), postings);
        transaction.complete(entry.getId(), clock.instant());
        return transactions.save(transaction);
    }
}
