package com.stratosphere.security;

import com.stratosphere.domain.user.Role;
import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

/**
 * Authentication principal carried through the SecurityContext.
 * Immutable. Pulled out of the JWT on every request.
 */
@Getter
public class StratospherePrincipal extends AbstractAuthenticationToken {

    private final String userId;
    private final String email;
    private final Role role;
    private final String organizationId;

    public StratospherePrincipal(String userId, String email, Role role, String organizationId) {
        super(toAuthorities(role));
        this.userId = userId;
        this.email = email;
        this.role = role;
        this.organizationId = organizationId;
        setAuthenticated(true);
    }

    private static List<GrantedAuthority> toAuthorities(Role role) {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public Object getCredentials() {
        return null;
    }

    @Override
    public Object getPrincipal() {
        return userId;
    }

    @Override
    public String getName() {
        return email;
    }
}
