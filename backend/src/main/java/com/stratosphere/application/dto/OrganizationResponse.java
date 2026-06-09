package com.stratosphere.application.dto;

import com.stratosphere.domain.common.Status;

public record OrganizationResponse(
        String organizationId,
        String organizationName,
        String description,
        Status status,
        java.time.Instant createdAt,
        java.time.Instant updatedAt,
        String createdBy,
        String updatedBy
) {}
