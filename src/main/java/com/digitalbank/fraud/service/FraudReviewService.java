package com.digitalbank.fraud.service;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.fraud.dto.FraudCaseResponse;
import com.digitalbank.fraud.entity.FraudCase;
import com.digitalbank.fraud.enums.FraudCaseStatus;
import com.digitalbank.fraud.mapper.FraudCaseMapper;
import com.digitalbank.fraud.repository.FraudCaseRepository;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.service.TransferReviewService;

@Service
@RequiredArgsConstructor
public class FraudReviewService {

    private final FraudCaseRepository cases;
    private final BankTransactionRepository transactions;
    private final TransferReviewService transfers;
    private final FraudCaseMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<FraudCaseResponse> list(FraudCaseStatus status, Pageable pageable) {
        Page<FraudCase> page = cases.findByStatusInOrderByCreatedAtDesc(
                status == null ? List.of(FraudCaseStatus.values()) : List.of(status), pageable);
        Map<UUID, BankTransaction> byId = transactions.findAllById(
                        page.getContent().stream().map(FraudCase::getTransactionId).toList())
                .stream().collect(Collectors.toMap(BankTransaction::getId, Function.identity()));
        return PageResponse.of(page, c -> mapper.toResponse(c, byId.get(c.getTransactionId())));
    }

    @Transactional
    public FraudCaseResponse decide(CurrentUser reviewer, UUID caseId, boolean approved, String comment) {
        FraudCase fraudCase = cases.lockById(caseId).orElseThrow(() -> new ResourceNotFoundException("Dossier"));
        if (fraudCase.getStatus() != FraudCaseStatus.OPEN) {
            throw new BusinessRuleException("ALREADY_PROCESSED", "Ce dossier a déjà été traité");
        }
        if (approved) {
            transfers.approve(fraudCase.getTransactionId());
        } else {
            transfers.reject(fraudCase.getTransactionId());
        }
        fraudCase.decide(approved, reviewer.id(), comment, clock.instant());
        return mapper.toResponse(fraudCase, transactions.findById(fraudCase.getTransactionId()).orElseThrow());
    }
}
