package com.digitalbank.fraud.controller;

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
import com.digitalbank.fraud.dto.FraudCaseResponse;
import com.digitalbank.fraud.dto.ReviewRequest;
import com.digitalbank.fraud.enums.FraudCaseStatus;
import com.digitalbank.fraud.service.FraudReviewService;

@Tag(name = "Administration : fraude")
@RestController
@RequestMapping("/api/v1/admin/fraud/cases")
@RequiredArgsConstructor
public class FraudController {

    private final FraudReviewService service;
    private final CurrentUserProvider currentUser;

    @GetMapping
    PageResponse<FraudCaseResponse> list(@RequestParam(required = false) FraudCaseStatus status,
                                         @RequestParam(defaultValue = "0") @Min(0) int page,
                                         @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(status, PageRequest.of(page, size));
    }

    @Operation(summary = "Autoriser le virement suspendu")
    @PostMapping("/{id}/approve")
    FraudCaseResponse approve(@PathVariable UUID id, @Valid @RequestBody ReviewRequest request) {
        return service.decide(currentUser.get(), id, true, request.comment());
    }

    @Operation(summary = "Refuser le virement et libérer les fonds")
    @PostMapping("/{id}/reject")
    FraudCaseResponse reject(@PathVariable UUID id, @Valid @RequestBody ReviewRequest request) {
        return service.decide(currentUser.get(), id, false, request.comment());
    }
}
