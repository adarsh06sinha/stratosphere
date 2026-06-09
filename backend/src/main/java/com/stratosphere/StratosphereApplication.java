package com.stratosphere;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Stratosphere Backend - entrypoint.
 *
 * <p>Hexagonal layout. {@link com.stratosphere.api},
 * {@link com.stratosphere.application}, {@link com.stratosphere.domain},
 * {@link com.stratosphere.infrastructure} are listed explicitly so that
 * adding a new package without thinking about scan boundaries makes its
 * beans invisible - a deliberate safety net.
 */
@SpringBootApplication
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
@EnableCaching
@EnableAsync
public class StratosphereApplication {

    public static void main(String[] args) {
        SpringApplication.run(StratosphereApplication.class, args);
    }
}
