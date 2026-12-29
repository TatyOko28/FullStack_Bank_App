package com.digitalbank.auth.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.auth.dto.TokenResponse;
import com.digitalbank.auth.entity.RefreshToken;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.repository.RefreshTokenRepository;
import com.digitalbank.common.util.Hashing;
import com.digitalbank.config.BankProperties;

@Service
@RequiredArgsConstructor
public class TokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final JwtEncoder jwtEncoder;
    private final RefreshTokenRepository refreshTokens;
    private final BankProperties properties;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public TokenResponse issue(User user, UUID familyId) {
        BankProperties.Security security = properties.security();
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer(security.issuer())
                .audience(List.of(security.audience()))
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(security.accessTokenTtl()))
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .build();
        String access = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS256).build(), claims)).getTokenValue();

        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        refreshTokens.save(new RefreshToken(user.getId(), familyId, Hashing.sha256(refresh),
                now.plus(security.refreshTokenTtl())));
        return new TokenResponse(access, refresh, "Bearer", security.accessTokenTtl().toSeconds(), user.getRole());
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeExpired() {
        refreshTokens.deleteExpired(clock.instant());
    }
}
