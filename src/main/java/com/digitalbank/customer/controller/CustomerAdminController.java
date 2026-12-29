package com.digitalbank.customer.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.security.CurrentUserProvider;
import com.digitalbank.customer.dto.CustomerResponse;
import com.digitalbank.customer.dto.KycDecisionRequest;
import com.digitalbank.customer.enums.KycStatus;
import com.digitalbank.customer.service.CustomerService;

@Tag(name = "Administration : clients")
@RestController
@RequestMapping("/api/v1/admin/customers")
@RequiredArgsConstructor
public class CustomerAdminController {

    private final CustomerService service;
    private final CurrentUserProvider currentUser;

    @GetMapping
    PageResponse<CustomerResponse> search(@RequestParam(required = false) KycStatus status,
                                          @RequestParam(required = false) @Size(max = 100) String q,
                                          @RequestParam(defaultValue = "0") @Min(0) int page,
                                          @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.search(status, q, PageRequest.of(page, size));
    }

    @Operation(summary = "Valider ou refuser l'identité d'un client")
    @PatchMapping("/{id}/kyc")
    CustomerResponse reviewKyc(@PathVariable UUID id, @Valid @RequestBody KycDecisionRequest request) {
        return service.reviewKyc(currentUser.get(), id, request);
    }
}
