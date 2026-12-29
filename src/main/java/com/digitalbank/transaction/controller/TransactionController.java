package com.digitalbank.transaction.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.common.security.CurrentUserProvider;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.dto.TransferRequest;
import com.digitalbank.transaction.service.TransactionService;
import com.digitalbank.transaction.service.TransferService;

@Tag(name = "Virements et transactions")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TransactionController {

    private final TransferService transfers;
    private final TransactionService transactions;
    private final CurrentUserProvider currentUser;

    @Operation(summary = "Faire un virement",
            description = "Rejouer la même requête avec la même Idempotency-Key ne débite le compte qu'une fois.")
    @PostMapping("/transfers")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    TransactionResponse transfer(@RequestHeader("Idempotency-Key") String key,
                                 @Valid @RequestBody TransferRequest request) {
        return transfers.transfer(currentUser.get(), key, request);
    }

    @GetMapping("/transactions/{id}")
    TransactionResponse get(@PathVariable UUID id) {
        return transactions.get(currentUser.get(), id);
    }
}
