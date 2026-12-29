package com.digitalbank.account.controller;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.account.dto.AccountResponse;
import com.digitalbank.account.dto.ChangeStatusRequest;
import com.digitalbank.account.service.AccountService;

@Tag(name = "Administration : comptes")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AccountAdminController {

    private final AccountService accounts;

    @GetMapping("/customers/{customerId}/accounts")
    List<AccountResponse> list(@PathVariable UUID customerId) {
        return accounts.listForCustomer(customerId);
    }

    @Operation(summary = "Geler, réactiver ou clôturer un compte")
    @PatchMapping("/accounts/{id}/status")
    AccountResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeStatusRequest request) {
        return accounts.changeStatus(id, request.status());
    }
}
