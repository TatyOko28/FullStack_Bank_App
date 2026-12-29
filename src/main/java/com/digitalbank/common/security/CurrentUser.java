package com.digitalbank.common.security;

import java.util.UUID;

import com.digitalbank.auth.enums.Role;

public record CurrentUser(UUID id, String email, Role role) {
}
