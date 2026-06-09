package com.stratosphere.domain.common;

/**
 * Marker interface for all strong-typed IDs in the domain.
 * Implementations should be {@code record}s wrapping a {@code String} or {@code UUID}.
 */
public interface DomainId {
    String value();
}
