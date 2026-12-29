package com.digitalbank.loan.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.security.CurrentUserProvider;
import com.digitalbank.loan.dto.LoanDetailResponse;
import com.digitalbank.loan.dto.LoanRejectionRequest;
import com.digitalbank.loan.dto.LoanResponse;
import com.digitalbank.loan.enums.LoanStatus;
import com.digitalbank.loan.service.LoanService;

@Tag(name = "Administration : prêts")
@RestController
@RequestMapping("/api/v1/admin/loans")
@RequiredArgsConstructor
public class LoanAdminController {

    private final LoanService service;
    private final CurrentUserProvider currentUser;

    @GetMapping
    PageResponse<LoanResponse> list(@RequestParam(required = false) LoanStatus status,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(status, PageRequest.of(page, size));
    }

    @GetMapping("/{id}")
    LoanDetailResponse get(@PathVariable UUID id) {
        return service.get(currentUser.get(), id);
    }

    @Operation(summary = "Accorder le prêt et verser les fonds")
    @PostMapping("/{id}/approve")
    LoanDetailResponse approve(@PathVariable UUID id) {
        return service.approve(currentUser.get(), id);
    }

    @PostMapping("/{id}/reject")
    LoanResponse reject(@PathVariable UUID id, @Valid @RequestBody LoanRejectionRequest request) {
        return service.reject(currentUser.get(), id, request.reason());
    }
}
