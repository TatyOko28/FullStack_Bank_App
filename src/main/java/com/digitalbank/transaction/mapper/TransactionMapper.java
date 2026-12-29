package com.digitalbank.transaction.mapper;

import org.springframework.stereotype.Component;

import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.BankTransaction;

@Component
public class TransactionMapper {

    public TransactionResponse toResponse(BankTransaction t) {
        return new TransactionResponse(t.getId(), t.getReference(), t.getType(), t.getStatus(), t.getSourceIban(),
                t.getDestinationIban(), t.getAmount(), t.getCurrency(), t.getDescription(), t.getFailureReason(),
                t.getCreatedAt(), t.getCompletedAt());
    }
}
