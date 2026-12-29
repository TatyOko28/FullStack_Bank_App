package com.digitalbank.card.controller;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.card.dto.CardLimitRequest;
import com.digitalbank.card.dto.CardPaymentRequest;
import com.digitalbank.card.dto.CardResponse;
import com.digitalbank.card.dto.IssueCardRequest;
import com.digitalbank.card.dto.IssuedCardResponse;
import com.digitalbank.card.enums.CardStatus;
import com.digitalbank.card.service.CardService;
import com.digitalbank.common.security.CurrentUserProvider;
import com.digitalbank.transaction.dto.TransactionResponse;

@Tag(name = "Cartes")
@RestController
@RequestMapping("/api/v1/cards")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CardController {

    private final CardService service;
    private final CurrentUserProvider currentUser;

    @Operation(summary = "Créer une carte ; numéro et cryptogramme ne sont affichés qu'une fois")
    @PostMapping
    ResponseEntity<IssuedCardResponse> issue(@Valid @RequestBody IssueCardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(service.issue(currentUser.get(), request));
    }

    @GetMapping
    List<CardResponse> list() {
        return service.listMine(currentUser.get());
    }

    @PostMapping("/{id}/freeze")
    CardResponse freeze(@PathVariable UUID id) {
        return service.changeStatus(currentUser.get(), id, CardStatus.FROZEN);
    }

    @PostMapping("/{id}/unfreeze")
    CardResponse unfreeze(@PathVariable UUID id) {
        return service.changeStatus(currentUser.get(), id, CardStatus.ACTIVE);
    }

    @Operation(summary = "Mettre en opposition, définitivement")
    @PostMapping("/{id}/block")
    CardResponse block(@PathVariable UUID id) {
        return service.changeStatus(currentUser.get(), id, CardStatus.BLOCKED);
    }

    @PatchMapping("/{id}/limit")
    CardResponse changeLimit(@PathVariable UUID id, @Valid @RequestBody CardLimitRequest request) {
        return service.changeLimit(currentUser.get(), id, request.dailyLimit());
    }

    @Operation(summary = "Simuler un paiement par carte")
    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    TransactionResponse pay(@RequestHeader("Idempotency-Key") String key, @PathVariable UUID id,
                            @Valid @RequestBody CardPaymentRequest request) {
        return service.pay(currentUser.get(), key, id, request);
    }
}
