package com.stratosphere.domain.common;

/**
 * Lifecycle status for any aggregate that supports activation/deactivation.
 * Kept as a domain-level enum so other modules can reference it without
 * coupling to a specific persistence representation.
 */
public enum Status {
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    DELETED
}
