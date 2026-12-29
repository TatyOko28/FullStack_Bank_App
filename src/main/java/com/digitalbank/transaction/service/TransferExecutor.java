package com.digitalbank.transaction.service;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.validator.Iban;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.idempotency.IdempotencyService;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.service.OutboxService;
import com.digitalbank.fraud.dto.FraudAssessment;
import com.digitalbank.fraud.service.FraudService;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.dto.TransferRequest;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.enums.TransactionType;
import com.digitalbank.transaction.exception.InvalidTransferException;
import com.digitalbank.transaction.mapper.TransactionMapper;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.validator.TransferValidator;

/** Exécute un virement de façon atomique, idempotente et sûre en concurrence. */
@Service
@RequiredArgsConstructor
public class TransferExecutor {

    private final AccountRepository accounts;
    private final BankTransactionRepository transactions;
    private final TransferValidator validator;
    private final MoneyMovementService movements;
    private final FraudService fraud;
    private final IdempotencyService idempotency;
    private final TransactionMapper mapper;
    private final OutboxService outbox;

    @Transactional
    public TransactionResponse execute(CurrentUser user, String key, TransferRequest request, int externalScore) {
        UUID id = idempotency.execute(user.id(), "TRANSFER", key, request.toString(),
                () -> doTransfer(user, request, externalScore));
        return mapper.toResponse(transactions.findById(id).orElseThrow());
    }

    private UUID doTransfer(CurrentUser user, TransferRequest request, int externalScore) {
        String iban = Iban.normalize(request.destinationIban());
        if (!Iban.isValid(iban)) {
            throw new InvalidTransferException("INVALID_IBAN", "IBAN bénéficiaire invalide");
        }
        UUID destinationId = accounts.findIdByIban(iban).orElseThrow(() -> new InvalidTransferException(
                "UNKNOWN_BENEFICIARY", "Aucun compte ne correspond à cet IBAN dans la banque"));
        if (destinationId.equals(request.sourceAccountId())) {
            throw new InvalidTransferException("SAME_ACCOUNT", "Les comptes source et bénéficiaire sont identiques");
        }

        List<Account> locked = accounts.lockAll(List.of(request.sourceAccountId(), destinationId));
        Account source = find(locked, request.sourceAccountId());
        Account destination = find(locked, destinationId);
        validator.validate(user, source, destination, request.amount());

        BankTransaction transfer = new BankTransaction(TransactionType.TRANSFER, source, destination, request.amount(),
                request.description().trim(), user.id());
        FraudAssessment assessment = fraud.assess(source, destination, request.amount(), externalScore);
        switch (assessment.decision()) {
            case ALLOW -> {
                movements.settleTransfer(transfer, source, destination);
                publish(EventType.TRANSFER_SENT, transfer, source.getOwnerUserId());
                publish(EventType.TRANSFER_RECEIVED, transfer, destination.getOwnerUserId());
            }
            case REVIEW -> {
                source.hold(request.amount());
                transfer.sendToReview();
                transactions.save(transfer);
                fraud.openCase(transfer, assessment);
                publish(EventType.TRANSFER_UNDER_REVIEW, transfer, source.getOwnerUserId());
            }
            case BLOCK -> {
                transfer.reject("Refusé par le contrôle de sécurité");
                transactions.save(transfer);
                fraud.openCase(transfer, assessment);
                publish(EventType.TRANSFER_REJECTED, transfer, source.getOwnerUserId());
            }
        }
        return transfer.getId();
    }

    private static Account find(List<Account> accounts, UUID id) {
        return accounts.stream().filter(a -> a.getId().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Compte"));
    }

    private void publish(EventType type, BankTransaction tx, UUID userId) {
        outbox.publish(type, tx.getId(), userId, TransferReviewService.eventData(tx));
    }
}
