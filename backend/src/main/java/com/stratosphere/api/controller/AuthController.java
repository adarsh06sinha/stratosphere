package com.stratosphere.api.controller;

import com.stratosphere.api.wrapper.ApiResponse;
import com.stratosphere.application.dto.ChangePasswordRequest;
import com.stratosphere.application.dto.CreateUserRequest;
import com.stratosphere.application.dto.ForgotPasswordRequest;
import com.stratosphere.application.dto.LoginRequest;
import com.stratosphere.application.dto.RefreshTokenRequest;
import com.stratosphere.application.dto.ResetPasswordRequest;
import com.stratosphere.application.dto.TokenPair;
import com.stratosphere.application.dto.UserResponse;
import com.stratosphere.application.service.AuthService;
import com.stratosphere.security.SecurityUtil;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication", description = "Login, refresh, password lifecycle")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Register a new user account")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody CreateUserRequest req) {
        UserResponse user = authService.register(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(user, "User registered successfully"));
    }

    @Operation(summary = "Exchange credentials for an access + refresh token pair")
    @RateLimiter(name = "authEndpoints")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<TokenPair>> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(authService.login(req), "Login successful"));
    }

    @Operation(summary = "Rotate a refresh token for a new access token")
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenPair>> refresh(@Valid @RequestBody RefreshTokenRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(authService.refresh(req.refreshToken()), "Token refreshed"));
    }

    @Operation(summary = "Revoke all refresh tokens for the current user")
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        String userId = SecurityUtil.currentUserId().orElseThrow();
        authService.logout(userId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Logged out"));
    }

    @Operation(summary = "Change the current user's password")
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        String userId = SecurityUtil.currentUserId().orElseThrow();
        authService.changePassword(userId, req);
        return ResponseEntity.ok(ApiResponse.ok(null, "Password changed successfully"));
    }

    @Operation(summary = "Send a password reset email (does not reveal whether email exists)")
    @RateLimiter(name = "authEndpoints")
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        authService.forgotPassword(req);
        // Always 200 with generic message - security best practice.
        return ResponseEntity.ok(ApiResponse.ok(null, "If the email exists, a reset link has been sent"));
    }

    @Operation(summary = "Complete a password reset using a reset token")
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ResponseEntity.ok(ApiResponse.ok(null, "Password has been reset"));
    }
}
