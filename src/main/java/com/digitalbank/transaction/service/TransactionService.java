package com.digitalbank.transaction.service;

import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.service.AccountService;
import com.digitalbank.account.validator.AccountValidator;
import com.digitalbank.account.validator.Iban;
import com.digitalbank.auth.enums.Role;
import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.idempotency.IdempotencyService;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.service.OutboxService;
import com.digitalbank.transaction.dto.CashOperationRequest;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.enums.TransactionStatus;
import com.digitalbank.transaction.mapper.TransactionMapper;
import com.digitalbank.transaction.repository.BankTransactionRepository;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final BankTransactionRepository transactions;
    private final AccountRepository accounts;
    private final AccountService accountService;
    private final AccountValidator accountValidator;
    private final MoneyMovementService movements;
    private final IdempotencyService idempotency;
    private final TransactionMapper mapper;
    private final OutboxService outbox;

    @Transactional
    public TransactionResponse deposit(CurrentUser teller, String key, CashOperationRequest request) {
        return respond(idempotency.execute(teller.id(), "DEPOSIT", key, request.toString(), () -> {
            Account account = lockByIban(request.iban());
            accountValidator.requireCreditable(account);
            BankTransaction tx = movements.deposit(account, request.amount(), request.description(), teller.id());
            notifyOwner(EventType.DEPOSIT_COMPLETED, tx, account);
            return tx.getId();
        }));
    }

    @Transactional
    public TransactionResponse withdraw(CurrentUser teller, String key, CashOperationRequest request) {
        return respond(idempotency.execute(teller.id(), "WITHDRAWAL", key, request.toString(), () -> {
            Account account = lockByIban(request.iban());
            accountValidator.requireDebitable(account);
            BankTransaction tx = movements.withdraw(account, request.amount(), request.description(), teller.id());
            notifyOwner(EventType.WITHDRAWAL_COMPLETED, tx, account);
            return tx.getId();
        }));
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> history(CurrentUser user, UUID accountId, Pageable pageable) {
        accountService.requireAccessible(user, accountId);
        return PageResponse.of(transactions.history(accountId, pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(CurrentUser user, UUID id) {
        BankTransaction tx = transactions.findById(id).orElseThrow(() -> new ResourceNotFoundException("Transaction"));
        boolean visible = user.role() != Role.CUSTOMER
                || owns(user, tx.getSourceAccountId())
                || (tx.getStatus() == TransactionStatus.COMPLETED && owns(user, tx.getDestinationAccountId()));
        if (!visible) {
            throw new ResourceNotFoundException("Transaction");
        }
        return mapper.toResponse(tx);
    }

    private boolean owns(CurrentUser user, UUID accountId) {
        return accountId != null && accounts.findById(accountId).filter(a -> a.isOwnedBy(user.id())).isPresent();
    }

    private Account lockByIban(String iban) {
        return accounts.lockOne(accounts.findIdByIban(Iban.normalize(iban))
                .orElseThrow(() -> new ResourceNotFoundException("Compte")));
    }

    private void notifyOwner(EventType type, BankTransaction tx, Account account) {
        outbox.publish(type, tx.getId(), account.getOwnerUserId(), Map.of("amount", tx.getAmount().toPlainString(),
                "currency", tx.getCurrency().name(), "iban", account.getIban(), "reference", tx.getReference()));
    }

    private TransactionResponse respond(UUID id) {
        return mapper.toResponse(transactions.findById(id).orElseThrow());
    }
}
