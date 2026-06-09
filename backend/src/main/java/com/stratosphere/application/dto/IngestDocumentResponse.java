package com.stratosphere.application.dto;

public record IngestDocumentResponse(
        String documentId,
        int chunkCount,
        long ingestionLatencyMillis
) {}
