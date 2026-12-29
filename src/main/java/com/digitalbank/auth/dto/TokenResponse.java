package com.digitalbank.auth.dto;

import com.digitalbank.auth.enums.Role;

public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn, Role role) {
}
