package com.stratosphere.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Convenience helpers for resolving the current request's principal.
 */
public final class SecurityUtil {

    private SecurityUtil() {}

    public static Optional<StratospherePrincipal> currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof StratospherePrincipal sp) {
            return Optional.of(sp);
        }
        return Optional.empty();
    }

    public static Optional<String> currentUserId() {
        return currentPrincipal().map(StratospherePrincipal::getUserId);
    }

    public static Optional<String> currentEmail() {
        return currentPrincipal().map(StratospherePrincipal::getEmail);
    }
}
