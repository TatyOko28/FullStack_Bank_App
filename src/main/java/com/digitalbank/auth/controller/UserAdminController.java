package com.digitalbank.auth.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.auth.dto.CreateStaffRequest;
import com.digitalbank.auth.dto.UserResponse;
import com.digitalbank.auth.service.UserAdminService;
import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.security.CurrentUserProvider;

@Tag(name = "Administration : utilisateurs")
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserAdminService service;
    private final CurrentUserProvider currentUser;

    @GetMapping
    PageResponse<UserResponse> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(PageRequest.of(page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse create(@Valid @RequestBody CreateStaffRequest request) {
        return service.createStaff(request);
    }

    @PatchMapping("/{id}/enabled")
    UserResponse setEnabled(@PathVariable UUID id, @RequestParam boolean value) {
        return service.setEnabled(currentUser.get(), id, value);
    }
}
