package com.digitalbank.account.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.dto.AccountResponse;
import com.digitalbank.account.dto.OpenAccountRequest;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.enums.AccountStatus;
import com.digitalbank.account.exception.AccountNotOperationalException;
import com.digitalbank.account.mapper.AccountMapper;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.validator.AccountClosureGuard;
import com.digitalbank.account.validator.AccountValidator;
import com.digitalbank.account.validator.Iban;
import com.digitalbank.auth.enums.Role;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.customer.entity.Customer;
import com.digitalbank.customer.service.CustomerService;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.service.OutboxService;
import com.digitalbank.ledger.service.LedgerService;

@Service
@RequiredArgsConstructor
public class AccountService {

    private static final int MAX_OPEN_ACCOUNTS = 10;

    private final AccountRepository accounts;
    private final AccountMapper mapper;
    private final AccountValidator validator;
    private final CustomerService customers;
    private final LedgerService ledger;
    private final OutboxService outbox;
    private final List<AccountClosureGuard> closureGuards;

    @Transactional
    public AccountResponse open(CurrentUser user, OpenAccountRequest request) {
        Customer customer = customers.requireVerified(user.id());
        if (accounts.countOpen(user.id()) >= MAX_OPEN_ACCOUNTS) {
            throw new BusinessRuleException("TOO_MANY_ACCOUNTS", "Nombre maximal de comptes atteint");
        }
        Account account = accounts.saveAndFlush(new Account(customer.getId(), user.id(),
                Iban.generate(accounts.nextAccountNumber()), request.type(), request.currency()));
        ledger.openCustomerAccount(account);
        outbox.publish(EventType.ACCOUNT_OPENED, account.getId(), user.id(), Map.of("iban", account.getIban()));
        return mapper.toResponse(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> listMine(CurrentUser user) {
        return accounts.findByOwnerUserIdOrderByCreatedAt(user.id()).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> listForCustomer(UUID customerId) {
        return accounts.findByCustomerIdOrderByCreatedAt(customerId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse get(CurrentUser user, UUID id) {
        return mapper.toResponse(requireAccessible(user, id));
    }

    /** Le client voit ses comptes ; le personnel voit tous les comptes. */
    @Transactional(readOnly = true)
    public Account requireAccessible(CurrentUser user, UUID id) {
        Account account = accounts.findById(id).orElseThrow(() -> new ResourceNotFoundException("Compte"));
        if (user.role() == Role.CUSTOMER) {
            validator.requireOwner(account, user);
        }
        return account;
    }

    @Transactional
    public AccountResponse close(CurrentUser user, UUID id) {
        Account account = accounts.lockOne(id);
        validator.requireOwner(account, user);
        return changeStatus(account, AccountStatus.CLOSED);
    }

    @Transactional
    public AccountResponse changeStatus(UUID id, AccountStatus status) {
        return changeStatus(accounts.lockOne(id), status);
    }

    private AccountResponse changeStatus(Account account, AccountStatus status) {
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new AccountNotOperationalException("Ce compte est déjà clôturé");
        }
        if (status == AccountStatus.CLOSED) {
            if (account.getBalance().signum() != 0) {
                throw new BusinessRuleException("BALANCE_NOT_ZERO", "Videz le compte avant de le clôturer");
            }
            closureGuards.forEach(guard -> guard.checkClosable(account));
        }
        if (account.getStatus() != status) {
            account.changeStatus(status);
            outbox.publish(EventType.ACCOUNT_STATUS_CHANGED, account.getId(), account.getOwnerUserId(),
                    Map.of("iban", account.getIban(), "status", status.name()));
        }
        return mapper.toResponse(account);
    }
}
