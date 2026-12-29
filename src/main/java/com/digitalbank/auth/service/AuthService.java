package com.digitalbank.auth.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.auth.dto.LoginRequest;
import com.digitalbank.auth.dto.RegisterRequest;
import com.digitalbank.auth.dto.TokenResponse;
import com.digitalbank.auth.entity.RefreshToken;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.enums.Role;
import com.digitalbank.auth.exception.InvalidCredentialsException;
import com.digitalbank.auth.exception.InvalidRefreshTokenException;
import com.digitalbank.auth.repository.RefreshTokenRepository;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.common.exception.ConflictException;
import com.digitalbank.common.util.Hashing;
import com.digitalbank.config.BankProperties;
import com.digitalbank.customer.service.CustomerService;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final TokenService tokens;
    private final CustomerService customers;
    private final PasswordEncoder passwordEncoder;
    private final BankProperties properties;
    private final Clock clock;
    private volatile String dummyHash;

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        User user = createUser(request.email(), request.password(), Role.CUSTOMER);
        customers.create(user.getId(), user.getEmail(), request);
        return tokens.issue(user, UUID.randomUUID());
    }

    @Transactional
    public User createUser(String email, String password, Role role) {
        String normalized = normalize(email);
        if (users.existsByEmail(normalized)) {
            throw new ConflictException("EMAIL_ALREADY_USED", "Cette adresse e-mail est déjà utilisée");
        }
        return users.save(new User(normalized, passwordEncoder.encode(password), role));
    }

    /** L'échec est enregistré même si la méthode lève une exception, d'où noRollbackFor. */
    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public TokenResponse login(LoginRequest request) {
        Instant now = clock.instant();
        User user = users.lockByEmail(normalize(request.email())).orElse(null);
        if (user == null) {
            simulatePasswordCheck(request.password());
            throw new InvalidCredentialsException();
        }
        boolean matches = passwordEncoder.matches(request.password(), user.getPasswordHash());
        if (user.isLocked(now) || !user.isEnabled()) {
            throw new InvalidCredentialsException();
        }
        if (!matches) {
            user.loginFailed(properties.security().maxFailedAttempts(), now.plus(properties.security().lockDuration()));
            throw new InvalidCredentialsException();
        }
        user.loginSucceeded();
        return tokens.issue(user, UUID.randomUUID());
    }

    /** Rotation : chaque jeton ne sert qu'une fois. Un rejeu révoque toute la famille (vol probable). */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public TokenResponse refresh(String refreshToken) {
        Instant now = clock.instant();
        RefreshToken current = refreshTokens.lockByTokenHash(Hashing.sha256(refreshToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        if (current.getRevokedAt() != null) {
            log.warn("Jeton de rafraîchissement rejoué pour l'utilisateur {}", current.getUserId());
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            throw new InvalidRefreshTokenException();
        }
        User user = users.findById(current.getUserId()).orElseThrow(InvalidRefreshTokenException::new);
        if (current.getExpiresAt().isBefore(now) || !user.isEnabled()) {
            throw new InvalidRefreshTokenException();
        }
        current.revoke(now);
        return tokens.issue(user, current.getFamilyId());
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokens.lockByTokenHash(Hashing.sha256(refreshToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    /** Même durée de réponse que pour un compte existant : la présence d'un e-mail ne se devine pas. */
    private void simulatePasswordCheck(String password) {
        if (dummyHash == null) {
            dummyHash = passwordEncoder.encode("utilisateur-inconnu");
        }
        passwordEncoder.matches(password, dummyHash);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
