package com.stratosphere.application.service;

import com.stratosphere.application.dto.ChangePasswordRequest;
import com.stratosphere.application.dto.CreateUserRequest;
import com.stratosphere.application.dto.ForgotPasswordRequest;
import com.stratosphere.application.dto.LoginRequest;
import com.stratosphere.application.dto.ResetPasswordRequest;
import com.stratosphere.application.dto.TokenPair;
import com.stratosphere.application.dto.UserResponse;
import com.stratosphere.application.port.NotificationSender;
import com.stratosphere.config.SecurityProperties;
import com.stratosphere.domain.common.Status;
import com.stratosphere.domain.exception.InvalidCredentialsException;
import com.stratosphere.domain.exception.ResourceNotFoundException;
import com.stratosphere.infrastructure.persistence.entity.UserEntity;
import com.stratosphere.infrastructure.persistence.repository.UserRepository;
import com.stratosphere.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Authentication / password lifecycle / token rotation.
 * Composes JwtService + RefreshTokenService + UserService.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserService userService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final SecurityProperties properties;
    private final List<NotificationSender> notifiers;

    @Transactional
    public UserResponse register(CreateUserRequest req) {
        UserResponse created = userService.create(req);
        auditService.record("USER_REGISTERED", "User", created.id(), "self-register");
        return created;
    }

    @Transactional
    public TokenPair login(LoginRequest req) {
        UserEntity user = userRepository.findByEmailIgnoreCase(req.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getStatus() != Status.ACTIVE) {
            throw new InvalidCredentialsException();
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            auditService.record("LOGIN_FAILED", "User", user.getId(), "bad password");
            throw new InvalidCredentialsException();
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return issueTokens(user);
    }

    @Transactional
    public TokenPair refresh(String rawRefreshToken) {
        String userId = refreshTokenService.rotate(rawRefreshToken);
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return issueTokens(user);
    }

    @Transactional
    public void logout(String userId) {
        refreshTokenService.revokeAllForUser(userId);
        auditService.record("LOGOUT", "User", userId, null);
    }

    @Transactional
    public void changePassword(String userId, ChangePasswordRequest req) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        refreshTokenService.revokeAllForUser(userId);
        auditService.record("PASSWORD_CHANGED", "User", userId, null);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest req) {
        // Intentionally do not reveal whether the email exists.
        userRepository.findByEmailIgnoreCase(req.email()).ifPresent(user -> {
            // V2: persist a single-use, expiring reset token row; the link below is illustrative.
            String resetLink = "https://app.stratosphere.local/reset-password?token=PLACEHOLDER";
            notifiers.stream()
                    .filter(n -> n.channel() == NotificationSender.Channel.EMAIL)
                    .findFirst()
                    .ifPresent(n -> n.send(
                            user.getEmail(),
                            "Reset your Stratosphere password",
                            "Click here to reset: " + resetLink));
            auditService.record("PASSWORD_RESET_REQUESTED", "User", user.getId(), null);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        // V2: implement once a reset-token table exists.
        log.warn("resetPassword called - not yet wired to a reset-token store");
        throw new UnsupportedOperationException("Reset password is not yet implemented in this MVP");
    }

    private TokenPair issueTokens(UserEntity user) {
        String access = jwtService.issueAccessToken(
                user.getId(), user.getEmail(), user.getRole(), user.getOrganizationId());
        RefreshTokenService.IssuedToken refresh = refreshTokenService.issue(user.getId());
        long ttlSeconds = properties.getJwt().getAccessTokenTtl().getSeconds();
        auditService.record("LOGIN_SUCCESS", "User", user.getId(), null);
        return TokenPair.bearer(access, refresh.raw(), ttlSeconds);
    }
}
