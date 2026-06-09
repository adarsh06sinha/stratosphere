package com.stratosphere.application.dto;

import com.stratosphere.domain.common.Status;
import com.stratosphere.domain.user.Role;

import java.time.Instant;

public record UserResponse(
        String id,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        Role role,
        Status status,
        String organizationId,
        Instant lastLoginAt,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy
) {}
