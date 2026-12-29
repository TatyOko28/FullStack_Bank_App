package com.digitalbank.transaction.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.common.security.CurrentUserProvider;
import com.digitalbank.transaction.dto.CashOperationRequest;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.service.TransactionService;

@Tag(name = "Administration : guichet")
@RestController
@RequestMapping("/api/v1/admin/cash")
@RequiredArgsConstructor
public class CashDeskController {

    private final TransactionService transactions;
    private final CurrentUserProvider currentUser;

    @Operation(summary = "Déposer des espèces sur un compte client")
    @PostMapping("/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    TransactionResponse deposit(@RequestHeader("Idempotency-Key") String key,
                                @Valid @RequestBody CashOperationRequest request) {
        return transactions.deposit(currentUser.get(), key, request);
    }

    @Operation(summary = "Retirer des espèces d'un compte client")
    @PostMapping("/withdrawals")
    @ResponseStatus(HttpStatus.CREATED)
    TransactionResponse withdraw(@RequestHeader("Idempotency-Key") String key,
                                 @Valid @RequestBody CashOperationRequest request) {
        return transactions.withdraw(currentUser.get(), key, request);
    }
}
