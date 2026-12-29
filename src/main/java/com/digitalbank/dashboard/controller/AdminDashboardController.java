package com.digitalbank.dashboard.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.dashboard.dto.AdminDashboardResponse;
import com.digitalbank.dashboard.service.AdminDashboardService;

@Tag(name = "Administration : tableau de bord")
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService service;

    @GetMapping
    AdminDashboardResponse get() {
        return service.get();
    }
}
