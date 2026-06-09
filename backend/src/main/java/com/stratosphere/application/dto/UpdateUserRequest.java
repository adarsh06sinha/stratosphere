package com.stratosphere.application.dto;

import com.stratosphere.domain.user.Role;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Size(max = 30) @Pattern(regexp = "^[+0-9\\- ()]*$", message = "Invalid phone format") String phoneNumber,
        Role role,
        String organizationId
) {}
