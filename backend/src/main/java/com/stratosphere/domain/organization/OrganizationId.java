package com.stratosphere.domain.organization;

import com.stratosphere.domain.common.DomainId;

import java.util.UUID;

public record OrganizationId(String value) implements DomainId {
    public OrganizationId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("OrganizationId cannot be blank");
        }
    }

    public static OrganizationId newId() {
        return new OrganizationId(UUID.randomUUID().toString());
    }

    public static OrganizationId of(String value) {
        return new OrganizationId(value);
    }
}
