package com.digitalbank.account.controller;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.account.dto.AccountResponse;
import com.digitalbank.account.dto.OpenAccountRequest;
import com.digitalbank.account.service.AccountService;
import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.security.CurrentUserProvider;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.service.TransactionService;

@Tag(name = "Comptes")
@RestController
@RequestMapping("/api/v1/accounts")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accounts;
    private final TransactionService transactions;
    private final CurrentUserProvider currentUser;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse open(@Valid @RequestBody OpenAccountRequest request) {
        return accounts.open(currentUser.get(), request);
    }

    @GetMapping
    List<AccountResponse> list() {
        return accounts.listMine(currentUser.get());
    }

    @GetMapping("/{id}")
    AccountResponse get(@PathVariable UUID id) {
        return accounts.get(currentUser.get(), id);
    }

    @Operation(summary = "Clôturer un compte dont le solde est nul")
    @PostMapping("/{id}/close")
    AccountResponse close(@PathVariable UUID id) {
        return accounts.close(currentUser.get(), id);
    }

    @Operation(summary = "Historique des opérations")
    @GetMapping("/{id}/transactions")
    PageResponse<TransactionResponse> history(@PathVariable UUID id,
                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                              @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return transactions.history(currentUser.get(), id, PageRequest.of(page, size));
    }
}
