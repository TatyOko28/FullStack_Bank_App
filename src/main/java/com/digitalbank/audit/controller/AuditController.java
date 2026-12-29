package com.digitalbank.audit.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.audit.dto.AuditLogResponse;
import com.digitalbank.audit.repository.AuditLogRepository;
import com.digitalbank.common.dto.PageResponse;

@Tag(name = "Administration : audit")
@RestController
@RequestMapping("/api/v1/admin/audit")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AuditController {

    private final AuditLogRepository repository;

    @GetMapping
    PageResponse<AuditLogResponse> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                        @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return PageResponse.of(repository.findAllByOrderByOccurredAtDesc(PageRequest.of(page, size)),
                a -> new AuditLogResponse(a.getId(), a.getType(), a.getAggregateId(), a.getUserId(), a.getPayload(),
                        a.getOccurredAt()));
    }
}
