package com.digitalbank.auth.service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.auth.dto.CreateStaffRequest;
import com.digitalbank.auth.dto.UserResponse;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.enums.Role;
import com.digitalbank.auth.mapper.UserMapper;
import com.digitalbank.auth.repository.RefreshTokenRepository;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.security.CurrentUser;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AuthService authService;
    private final UserMapper mapper;
    private final Clock clock;

    @Transactional
    public UserResponse createStaff(CreateStaffRequest request) {
        if (request.role() == Role.CUSTOMER) {
            throw new BusinessRuleException("INVALID_ROLE", "Un client s'inscrit lui-même");
        }
        return mapper.toResponse(authService.createUser(request.email(), request.password(), request.role()));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Pageable pageable) {
        return PageResponse.of(users.findByRoleInOrderByCreatedAtDesc(List.of(Role.values()), pageable), mapper::toResponse);
    }

    @Transactional
    public UserResponse setEnabled(CurrentUser actor, UUID userId, boolean enabled) {
        if (actor.id().equals(userId)) {
            throw new BusinessRuleException("SELF_UPDATE", "Vous ne pouvez pas désactiver votre propre compte");
        }
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Utilisateur"));
        user.changeEnabled(enabled);
        if (!enabled) {
            refreshTokens.revokeAllForUser(userId, clock.instant());
        }
        return mapper.toResponse(user);
    }
}
