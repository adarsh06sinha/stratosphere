package com.stratosphere.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank @Size(min = 8, max = 100) String currentPassword,
        @NotBlank @Size(min = 8, max = 100) String newPassword
) {}
