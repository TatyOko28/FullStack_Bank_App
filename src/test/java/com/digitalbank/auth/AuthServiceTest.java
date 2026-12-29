package com.digitalbank.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.digitalbank.auth.dto.LoginRequest;
import com.digitalbank.auth.entity.RefreshToken;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.enums.Role;
import com.digitalbank.auth.exception.InvalidCredentialsException;
import com.digitalbank.auth.exception.InvalidRefreshTokenException;
import com.digitalbank.auth.repository.RefreshTokenRepository;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.auth.service.AuthService;
import com.digitalbank.auth.service.TokenService;
import com.digitalbank.common.util.Hashing;
import com.digitalbank.customer.service.CustomerService;
import com.digitalbank.support.TestProperties;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    @Mock
    private UserRepository users;
    @Mock
    private RefreshTokenRepository refreshTokens;
    @Mock
    private TokenService tokens;
    @Mock
    private CustomerService customers;
    @Mock
    private PasswordEncoder encoder;
    private AuthService service;
    private final User user = new User("alice@test.local", "hash", Role.CUSTOMER);

    @BeforeEach
    void setUp() {
        service = new AuthService(users, refreshTokens, tokens, customers, encoder, TestProperties.create(),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void locksTheAccountAfterFiveFailures() {
        when(users.lockByEmail("alice@test.local")).thenReturn(Optional.of(user));
        when(encoder.matches("mauvais", "hash")).thenReturn(false);
        when(encoder.matches("bon", "hash")).thenReturn(true);
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.login(new LoginRequest("alice@test.local", "mauvais")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        assertThat(user.isLocked(NOW)).isTrue();
        assertThatThrownBy(() -> service.login(new LoginRequest("alice@test.local", "bon")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(user.isLocked(NOW.plus(Duration.ofMinutes(16)))).isFalse();
    }

    @Test
    void revokesTheWholeFamilyWhenARefreshTokenIsReplayed() {
        UUID family = UUID.randomUUID();
        RefreshToken stolen = new RefreshToken(UUID.randomUUID(), family, Hashing.sha256("jeton"), NOW.plusSeconds(60));
        stolen.revoke(NOW.minusSeconds(10));
        when(refreshTokens.lockByTokenHash(Hashing.sha256("jeton"))).thenReturn(Optional.of(stolen));

        assertThatThrownBy(() -> service.refresh("jeton")).isInstanceOf(InvalidRefreshTokenException.class);
        verify(refreshTokens).revokeFamily(eq(family), eq(NOW));
        verify(tokens, never()).issue(any(), any());
    }
}
