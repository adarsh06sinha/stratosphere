package com.stratosphere.security;

import com.stratosphere.config.SecurityProperties;
import com.stratosphere.domain.exception.InvalidTokenException;
import com.stratosphere.domain.user.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Issues + verifies short-lived access JWTs.
 * Refresh tokens are opaque, stored hashed in DB; see {@code RefreshTokenService}.
 */
@Slf4j
@Service
public class JwtService {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_ORG = "orgId";

    private final SecurityProperties properties;
    private final SecretKey signingKey;

    public JwtService(SecurityProperties properties) {
        this.properties = properties;
        byte[] keyBytes = properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                "JWT secret must be at least 32 bytes (256 bits). Configure 'stratosphere.security.jwt.secret'.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String issueAccessToken(String userId, String email, Role role, String organizationId) {
        Instant now = Instant.now();
        Instant exp = now.plus(properties.getJwt().getAccessTokenTtl());
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(properties.getJwt().getIssuer())
                .subject(userId)
                .claim("email", email)
                .claim(CLAIM_ROLE, role.name())
                .claim(CLAIM_ORG, organizationId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public ParsedAccessToken verify(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(properties.getJwt().getIssuer())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return new ParsedAccessToken(
                    claims.getSubject(),
                    claims.get("email", String.class),
                    Role.valueOf(claims.get(CLAIM_ROLE, String.class)),
                    claims.get(CLAIM_ORG, String.class)
            );
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("JWT verification failed: {}", e.getMessage());
            throw new InvalidTokenException("Access token is invalid or expired");
        }
    }

    public record ParsedAccessToken(String userId, String email, Role role, String organizationId) {}
}
