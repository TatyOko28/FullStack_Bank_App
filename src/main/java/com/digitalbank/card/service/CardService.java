package com.digitalbank.card.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.service.AccountService;
import com.digitalbank.account.validator.AccountValidator;
import com.digitalbank.card.dto.CardPaymentRequest;
import com.digitalbank.card.dto.CardResponse;
import com.digitalbank.card.dto.IssueCardRequest;
import com.digitalbank.card.dto.IssuedCardResponse;
import com.digitalbank.card.entity.Card;
import com.digitalbank.card.enums.CardStatus;
import com.digitalbank.card.mapper.CardMapper;
import com.digitalbank.card.repository.CardRepository;
import com.digitalbank.card.validator.CardValidator;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.idempotency.IdempotencyService;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.config.BankProperties;
import com.digitalbank.customer.entity.Customer;
import com.digitalbank.customer.service.CustomerService;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.service.OutboxService;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.mapper.TransactionMapper;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.service.MoneyMovementService;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cards;
    private final CardMapper mapper;
    private final CardValidator validator;
    private final CardNumberGenerator generator;
    private final CustomerService customers;
    private final AccountService accountService;
    private final AccountRepository accounts;
    private final AccountValidator accountValidator;
    private final BankTransactionRepository transactions;
    private final TransactionMapper transactionMapper;
    private final MoneyMovementService movements;
    private final IdempotencyService idempotency;
    private final OutboxService outbox;
    private final BankProperties properties;
    private final Clock clock;

    @Transactional
    public IssuedCardResponse issue(CurrentUser user, IssueCardRequest request) {
        Customer customer = customers.requireVerified(user.id());
        Account account = accountService.requireAccessible(user, request.accountId());
        accountValidator.requireDebitable(account);
        validator.validateIssue(user.id());
        String number = generator.newNumber();
        LocalDate expiresOn = LocalDate.now(clock).plusYears(4);
        expiresOn = expiresOn.withDayOfMonth(expiresOn.lengthOfMonth());
        Card card = cards.save(new Card(account, request.type(), customer.fullName(), number.substring(12),
                generator.fingerprint(number), expiresOn, properties.card().defaultDailyLimit()));
        publish(EventType.CARD_ISSUED, card, Map.of("last4", card.getLast4()));
        return new IssuedCardResponse(mapper.toResponse(card), number, generator.cvv(number, expiresOn));
    }

    @Transactional(readOnly = true)
    public List<CardResponse> listMine(CurrentUser user) {
        return cards.findByUserIdOrderByCreatedAtDesc(user.id()).stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public CardResponse changeStatus(CurrentUser user, UUID id, CardStatus status) {
        Card card = lockOwned(user, id);
        if (card.getStatus() != status) {
            card.changeStatus(status);
            publish(EventType.CARD_STATUS_CHANGED, card, Map.of("last4", card.getLast4(), "status", status.name()));
        }
        return mapper.toResponse(card);
    }

    @Transactional
    public CardResponse changeLimit(CurrentUser user, UUID id, BigDecimal limit) {
        validator.validateLimit(limit);
        Card card = lockOwned(user, id);
        card.changeDailyLimit(limit);
        return mapper.toResponse(card);
    }

    /** Simule un paiement chez un commerçant. Ordre de verrouillage : carte, puis compte. */
    @Transactional
    public TransactionResponse pay(CurrentUser user, String key, UUID cardId, CardPaymentRequest request) {
        UUID id = idempotency.execute(user.id(), "CARD_PAYMENT", key, cardId + "|" + request, () -> {
            Card card = lockOwned(user, cardId);
            LocalDate today = LocalDate.now(clock);
            BigDecimal spent = transactions.cardSpendingSince(cardId, today.atStartOfDay(ZoneOffset.UTC).toInstant())
                    .orElse(BigDecimal.ZERO);
            validator.validatePayment(card, spent, request.amount(), today);
            Account account = accounts.lockOne(card.getAccountId());
            accountValidator.requireDebitable(account);
            BankTransaction payment = movements.payByCard(account, cardId, request.amount(), request.merchant().trim(),
                    user.id());
            publish(EventType.CARD_PAYMENT, card, Map.of("last4", card.getLast4(), "merchant", request.merchant().trim(),
                    "amount", request.amount().toPlainString(), "currency", account.getCurrency().name()));
            return payment.getId();
        });
        return transactionMapper.toResponse(transactions.findById(id).orElseThrow());
    }

    private Card lockOwned(CurrentUser user, UUID id) {
        return cards.lockById(id).filter(card -> card.getUserId().equals(user.id()))
                .orElseThrow(() -> new ResourceNotFoundException("Carte"));
    }

    private void publish(EventType type, Card card, Map<String, String> data) {
        outbox.publish(type, card.getId(), card.getUserId(), data);
    }
}
