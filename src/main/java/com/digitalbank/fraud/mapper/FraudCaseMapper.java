package com.digitalbank.fraud.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.digitalbank.fraud.dto.FraudCaseResponse;
import com.digitalbank.fraud.entity.FraudCase;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.mapper.TransactionMapper;

@Component
@RequiredArgsConstructor
public class FraudCaseMapper {

    private final TransactionMapper transactionMapper;

    public FraudCaseResponse toResponse(FraudCase c, BankTransaction transaction) {
        return new FraudCaseResponse(c.getId(), c.getScore(), c.getReasons(), c.getStatus(), c.getComment(),
                c.getCreatedAt(), c.getReviewedAt(), transactionMapper.toResponse(transaction));
    }
}
