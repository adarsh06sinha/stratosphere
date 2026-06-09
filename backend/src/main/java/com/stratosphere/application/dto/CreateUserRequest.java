package com.stratosphere.application.dto;

import com.stratosphere.domain.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 320) String email,
        @Size(max = 30) @Pattern(regexp = "^[+0-9\\- ()]*$", message = "Invalid phone format") String phoneNumber,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotNull Role role,
        String organizationId
) {}
