package com.digitalbank.transaction.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.validator.AccountValidator;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.service.OutboxService;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.enums.TransactionStatus;
import com.digitalbank.transaction.repository.BankTransactionRepository;

/** Dénoue un virement suspendu après la décision d'un analyste. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class TransferReviewService {

    private final BankTransactionRepository transactions;
    private final AccountRepository accounts;
    private final AccountValidator accountValidator;
    private final MoneyMovementService movements;
    private final OutboxService outbox;

    public void approve(UUID transactionId) {
        BankTransaction transfer = lockPending(transactionId);
        List<Account> locked = lockAccounts(transfer);
        Account source = byId(locked, transfer.getSourceAccountId());
        Account destination = byId(locked, transfer.getDestinationAccountId());
        accountValidator.requireDebitable(source);
        accountValidator.requireCreditable(destination);
        source.releaseHold(transfer.getAmount());
        movements.settleTransfer(transfer, source, destination);
        outbox.publish(EventType.TRANSFER_SENT, transfer.getId(), source.getOwnerUserId(), eventData(transfer));
        outbox.publish(EventType.TRANSFER_RECEIVED, transfer.getId(), destination.getOwnerUserId(), eventData(transfer));
    }

    public void reject(UUID transactionId) {
        BankTransaction transfer = lockPending(transactionId);
        Account source = byId(lockAccounts(transfer), transfer.getSourceAccountId());
        source.releaseHold(transfer.getAmount());
        transfer.reject("Refusé après vérification");
        outbox.publish(EventType.TRANSFER_REJECTED, transfer.getId(), source.getOwnerUserId(), eventData(transfer));
    }

    static Map<String, String> eventData(BankTransaction tx) {
        return Map.of("amount", tx.getAmount().toPlainString(), "currency", tx.getCurrency().name(),
                "reference", tx.getReference(), "from", tx.getSourceIban(), "to", tx.getDestinationIban());
    }

    private BankTransaction lockPending(UUID id) {
        BankTransaction tx = transactions.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Transaction"));
        if (tx.getStatus() != TransactionStatus.PENDING_REVIEW) {
            throw new BusinessRuleException("ALREADY_PROCESSED", "Ce virement a déjà été traité");
        }
        return tx;
    }

    private List<Account> lockAccounts(BankTransaction tx) {
        return accounts.lockAll(List.of(tx.getSourceAccountId(), tx.getDestinationAccountId()));
    }

    private static Account byId(List<Account> accounts, UUID id) {
        return accounts.stream().filter(a -> a.getId().equals(id)).findFirst().orElseThrow();
    }
}
