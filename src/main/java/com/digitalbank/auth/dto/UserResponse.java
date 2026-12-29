package com.digitalbank.auth.dto;

import java.time.Instant;
import java.util.UUID;

import com.digitalbank.auth.enums.Role;

public record UserResponse(UUID id, String email, Role role, boolean enabled, Instant createdAt) {
}
