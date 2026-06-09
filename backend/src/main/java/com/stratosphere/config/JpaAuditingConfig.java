package com.stratosphere.config;

import com.stratosphere.security.SecurityUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;

import java.util.Optional;

@Configuration
public class JpaAuditingConfig {

    /**
     * Feeds {@code @CreatedBy} / {@code @LastModifiedBy} on entities.
     * Falls back to "system" when there is no authenticated user
     * (background jobs, bootstrapping, tests).
     */
    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> Optional.of(SecurityUtil.currentEmail().orElse("system"));
    }
}
