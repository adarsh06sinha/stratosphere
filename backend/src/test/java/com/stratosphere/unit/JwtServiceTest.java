package com.stratosphere.unit;

import com.stratosphere.config.SecurityProperties;
import com.stratosphere.domain.exception.InvalidTokenException;
import com.stratosphere.domain.user.Role;
import com.stratosphere.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        SecurityProperties props = new SecurityProperties();
        props.getJwt().setSecret("test-secret-test-secret-test-secret-test-secret"); // >=32 bytes
        props.getJwt().setAccessTokenTtl(Duration.ofMinutes(5));
        props.getJwt().setIssuer("stratosphere-test");
        jwtService = new JwtService(props);
    }

    @Test
    void issues_and_verifies_a_token_round_trip() {
        String token = jwtService.issueAccessToken("user-1", "user@x.io", Role.ADMIN, "org-1");
        var parsed = jwtService.verify(token);
        assertThat(parsed.userId()).isEqualTo("user-1");
        assertThat(parsed.email()).isEqualTo("user@x.io");
        assertThat(parsed.role()).isEqualTo(Role.ADMIN);
        assertThat(parsed.organizationId()).isEqualTo("org-1");
    }

    @Test
    void rejects_tampered_token() {
        String token = jwtService.issueAccessToken("user-1", "user@x.io", Role.USER, null);
        String tampered = token.substring(0, token.length() - 4) + "AAAA";
        assertThatThrownBy(() -> jwtService.verify(tampered))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void rejects_short_secret() {
        SecurityProperties bad = new SecurityProperties();
        bad.getJwt().setSecret("too-short");
        assertThatThrownBy(() -> new JwtService(bad))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("256 bits");
    }
}
