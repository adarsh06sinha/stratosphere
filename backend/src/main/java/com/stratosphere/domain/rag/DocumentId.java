package com.stratosphere.domain.rag;

import com.stratosphere.domain.common.DomainId;

import java.util.UUID;

/**
 * Strongly-typed identifier for a {@link Document}.
 * Prevents accidental mixing with other aggregate IDs at compile time.
 */
public record DocumentId(String value) implements DomainId {
    public DocumentId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("DocumentId cannot be blank");
        }
    }

    public static DocumentId newId() {
        return new DocumentId(UUID.randomUUID().toString());
    }

    public static DocumentId of(String value) {
        return new DocumentId(value);
    }
}
