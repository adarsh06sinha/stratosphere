package com.stratosphere.application.dto;

import jakarta.validation.constraints.Size;

public record UpdateOrganizationRequest(
        @Size(max = 200) String organizationName,
        @Size(max = 1000) String description
) {}
