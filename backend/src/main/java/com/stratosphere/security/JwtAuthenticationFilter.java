package com.stratosphere.security;

import com.stratosphere.domain.exception.InvalidTokenException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Pulls a Bearer token off the Authorization header, verifies it,
 * and installs a {@link StratospherePrincipal} into the SecurityContext.
 *
 * <p>Per-request only; the SecurityContext is cleared by Spring after each request.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader(AUTH_HEADER);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length());
            try {
                var parsed = jwtService.verify(token);
                var principal = new StratospherePrincipal(
                        parsed.userId(),
                        parsed.email(),
                        parsed.role(),
                        parsed.organizationId()
                );
                SecurityContextHolder.getContext().setAuthentication(principal);
            } catch (InvalidTokenException ex) {
                log.debug("Rejecting request - invalid JWT: {}", ex.getMessage());
                // Don't throw - let downstream return 401 via entry point.
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
