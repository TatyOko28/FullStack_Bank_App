package com.digitalbank.loan.controller;

import java.util.List;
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
import com.digitalbank.loan.dto.LoanApplicationRequest;
import com.digitalbank.loan.dto.LoanDetailResponse;
import com.digitalbank.loan.dto.LoanResponse;
import com.digitalbank.loan.dto.LoanSimulationRequest;
import com.digitalbank.loan.dto.LoanSimulationResponse;
import com.digitalbank.loan.service.LoanService;

@Tag(name = "Prêts")
@RestController
@RequestMapping("/api/v1/loans")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService service;
    private final CurrentUserProvider currentUser;

    @Operation(summary = "Simuler un prêt sans engagement")
    @PostMapping("/simulations")
    LoanSimulationResponse simulate(@Valid @RequestBody LoanSimulationRequest request) {
        return service.simulate(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LoanResponse apply(@RequestHeader("Idempotency-Key") String key,
                       @Valid @RequestBody LoanApplicationRequest request) {
        return service.apply(currentUser.get(), key, request);
    }

    @GetMapping
    List<LoanResponse> list() {
        return service.listMine(currentUser.get());
    }

    @GetMapping("/{id}")
    LoanDetailResponse get(@PathVariable UUID id) {
        return service.get(currentUser.get(), id);
    }

    @Operation(summary = "Régler la prochaine échéance")
    @PostMapping("/{id}/repayments")
    LoanDetailResponse pay(@RequestHeader("Idempotency-Key") String key, @PathVariable UUID id) {
        return service.payNextInstallment(currentUser.get(), key, id);
    }
}
