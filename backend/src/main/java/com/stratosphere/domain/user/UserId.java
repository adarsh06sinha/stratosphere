package com.stratosphere.domain.user;

import com.stratosphere.domain.common.DomainId;

import java.util.UUID;

/**
 * Strongly-typed identifier for {@link User}.
 * Prevents accidental mixing with other aggregate IDs at compile time.
 */
public record UserId(String value) implements DomainId {
    public UserId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("UserId cannot be blank");
        }
    }

    public static UserId newId() {
        return new UserId(UUID.randomUUID().toString());
    }

    public static UserId of(String value) {
        return new UserId(value);
    }
}
