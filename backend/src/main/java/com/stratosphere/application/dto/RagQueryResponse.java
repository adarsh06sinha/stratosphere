package com.stratosphere.application.dto;

import com.stratosphere.domain.rag.DocumentSource;

import java.util.List;

public record RagQueryResponse(
        String question,
        String answer,
        List<Citation> citations,
        long latencyMillis,
        String embeddingModel,
        String chatModel
) {
    public record Citation(
            String documentId,
            DocumentSource source,
            String title,
            String url,
            int chunkOrdinal,
            double score,
            String snippet
    ) {}
}
