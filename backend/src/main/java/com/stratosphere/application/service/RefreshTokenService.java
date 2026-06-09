package com.stratosphere.application.service;

import com.stratosphere.config.SecurityProperties;
import com.stratosphere.domain.exception.InvalidTokenException;
import com.stratosphere.infrastructure.persistence.entity.RefreshTokenEntity;
import com.stratosphere.infrastructure.persistence.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/**
 * Refresh tokens are opaque random strings. We never store the raw value;
 * only a SHA-256 hash is persisted so a DB leak does not yield usable tokens.
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom RNG = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final SecurityProperties properties;

    @Transactional
    public IssuedToken issue(String userId) {
        byte[] random = new byte[48];
        RNG.nextBytes(random);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        String hash = sha256(raw);

        RefreshTokenEntity entity = RefreshTokenEntity.builder()
                .id(UUID.randomUUID().toString())
                .userId(userId)
                .tokenHash(hash)
                .expiresAt(Instant.now().plus(properties.getJwt().getRefreshTokenTtl()))
                .revoked(false)
                .createdAt(Instant.now())
                .build();
        repository.save(entity);
        return new IssuedToken(raw, entity.getExpiresAt());
    }

    @Transactional
    public String rotate(String rawToken) {
        RefreshTokenEntity entity = repository.findByTokenHash(sha256(rawToken))
                .orElseThrow(() -> new InvalidTokenException("Refresh token not recognized"));
        if (entity.isRevoked()) {
            throw new InvalidTokenException("Refresh token has been revoked");
        }
        if (entity.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidTokenException("Refresh token has expired");
        }
        entity.setRevoked(true);
        repository.save(entity);
        return entity.getUserId();
    }

    @Transactional
    public void revokeAllForUser(String userId) {
        repository.revokeAllForUser(userId);
    }

    public record IssuedToken(String raw, Instant expiresAt) {}

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
