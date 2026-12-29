package com.digitalbank.customer.service;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.auth.dto.RegisterRequest;
import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.customer.dto.CustomerResponse;
import com.digitalbank.customer.dto.KycDecisionRequest;
import com.digitalbank.customer.dto.UpdateContactRequest;
import com.digitalbank.customer.entity.Customer;
import com.digitalbank.customer.enums.KycStatus;
import com.digitalbank.customer.exception.KycNotVerifiedException;
import com.digitalbank.customer.mapper.CustomerMapper;
import com.digitalbank.customer.repository.CustomerRepository;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.service.OutboxService;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customers;
    private final CustomerMapper mapper;
    private final OutboxService outbox;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public Customer create(UUID userId, String email, RegisterRequest request) {
        Customer customer = new Customer(userId, email, request.firstName().trim(), request.lastName().trim(),
                request.birthDate());
        customer.updateContact(request.phone(), request.address(), request.city(), request.country());
        customers.save(customer);
        outbox.publish(EventType.CUSTOMER_REGISTERED, customer.getId(), userId, Map.of("name", customer.getFirstName()));
        return customer;
    }

    @Transactional(readOnly = true)
    public CustomerResponse getMine(CurrentUser user) {
        return mapper.toResponse(byUser(user.id()));
    }

    @Transactional
    public CustomerResponse updateMine(CurrentUser user, UpdateContactRequest request) {
        Customer customer = byUser(user.id());
        customer.updateContact(request.phone(), request.address(), request.city(), request.country());
        return mapper.toResponse(customer);
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> search(KycStatus status, String query, Pageable pageable) {
        String search = "%" + (query == null ? "" : query.trim().toLowerCase(Locale.ROOT)) + "%";
        return PageResponse.of(customers.search(
                status == null ? List.of(KycStatus.values()) : List.of(status), search, pageable), mapper::toResponse);
    }

    @Transactional
    public CustomerResponse reviewKyc(CurrentUser reviewer, UUID customerId, KycDecisionRequest request) {
        Customer customer = customers.findById(customerId).orElseThrow(() -> new ResourceNotFoundException("Client"));
        if (customer.getKycStatus() == KycStatus.VERIFIED) {
            throw new BusinessRuleException("KYC_ALREADY_VERIFIED", "Ce client est déjà vérifié");
        }
        customer.reviewKyc(request.approved(), request.comment(), reviewer.id(), clock.instant());
        outbox.publish(request.approved() ? EventType.KYC_VERIFIED : EventType.KYC_REJECTED, customer.getId(),
                customer.getUserId(), Map.of("comment", Objects.requireNonNullElse(request.comment(), "")));
        return mapper.toResponse(customer);
    }

    /** Client de l'utilisateur, à condition que son identité soit vérifiée. */
    @Transactional(readOnly = true)
    public Customer requireVerified(UUID userId) {
        Customer customer = byUser(userId);
        if (customer.getKycStatus() != KycStatus.VERIFIED) {
            throw new KycNotVerifiedException();
        }
        return customer;
    }

    private Customer byUser(UUID userId) {
        return customers.findByUserId(userId).orElseThrow(() -> new ResourceNotFoundException("Profil client"));
    }
}
