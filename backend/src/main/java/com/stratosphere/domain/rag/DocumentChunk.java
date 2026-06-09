package com.stratosphere.domain.rag;

/**
 * A chunk of a document - the unit of retrieval. Always tied back to its
 * parent {@link DocumentId} so the API can construct citations after a
 * similarity search returns chunk ids.
 *
 * <p>{@code ordinal} is the chunk's position within the parent document
 * (0-based). Useful when reconstructing surrounding context for the LLM.
 */
public record DocumentChunk(
        String id,
        DocumentId documentId,
        int ordinal,
        String text,
        int tokenCount
) {
    public DocumentChunk {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("chunk id required");
        if (documentId == null) throw new IllegalArgumentException("documentId required");
        if (text == null || text.isBlank()) throw new IllegalArgumentException("text required");
        if (ordinal < 0) throw new IllegalArgumentException("ordinal must be non-negative");
        if (tokenCount < 0) throw new IllegalArgumentException("tokenCount must be non-negative");
    }
}
