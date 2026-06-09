package com.stratosphere.application.dto;

public record RagStatsResponse(
        long indexedChunks,
        long indexedDocuments,
        String embeddingModel,
        int embeddingDimension,
        String chatModel
) {}
