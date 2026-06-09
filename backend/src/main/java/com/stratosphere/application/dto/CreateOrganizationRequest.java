package com.stratosphere.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateOrganizationRequest(
        @NotBlank @Size(max = 200) String organizationName,
        @Size(max = 1000) String description
) {}
