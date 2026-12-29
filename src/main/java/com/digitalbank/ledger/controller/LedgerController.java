package com.digitalbank.ledger.controller;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.ledger.dto.ReconciliationReport;
import com.digitalbank.ledger.dto.TrialBalanceLine;
import com.digitalbank.ledger.service.ReconciliationService;

@Tag(name = "Administration : comptabilité")
@RestController
@RequestMapping("/api/v1/admin/ledger")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class LedgerController {

    private final ReconciliationService service;

    @Operation(summary = "Balance générale")
    @GetMapping("/trial-balance")
    List<TrialBalanceLine> trialBalance() {
        return service.trialBalance();
    }

    @Operation(summary = "Rapprochement soldes / journal")
    @GetMapping("/reconciliation")
    ReconciliationReport reconcile() {
        return service.reconcile();
    }
}
