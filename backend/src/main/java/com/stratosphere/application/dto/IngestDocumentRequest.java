package com.stratosphere.application.dto;

import com.stratosphere.domain.rag.DocumentSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record IngestDocumentRequest(
        @NotNull DocumentSource source,
        @NotBlank @Size(max = 500) String title,
        @Size(max = 2000) String url,
        @NotBlank String content,
        Map<String, String> metadata
) {}
