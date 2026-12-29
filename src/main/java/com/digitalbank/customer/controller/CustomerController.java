package com.digitalbank.customer.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.common.security.CurrentUserProvider;
import com.digitalbank.customer.dto.CustomerResponse;
import com.digitalbank.customer.dto.UpdateContactRequest;
import com.digitalbank.customer.service.CustomerService;

@Tag(name = "Client")
@RestController
@RequestMapping("/api/v1/customers/me")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService service;
    private final CurrentUserProvider currentUser;

    @GetMapping
    CustomerResponse me() {
        return service.getMine(currentUser.get());
    }

    @PutMapping
    CustomerResponse update(@Valid @RequestBody UpdateContactRequest request) {
        return service.updateMine(currentUser.get(), request);
    }
}
