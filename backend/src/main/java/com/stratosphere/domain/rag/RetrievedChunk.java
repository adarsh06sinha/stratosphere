package com.stratosphere.domain.rag;

/**
 * One ranked retrieval result. Chunk + parent doc metadata + similarity score.
 * The application layer assembles these into a context window for the LLM
 * and into citations on the response.
 */
public record RetrievedChunk(
        DocumentChunk chunk,
        Document parent,
        double score
) {
    public RetrievedChunk {
        if (chunk == null) throw new IllegalArgumentException("chunk required");
        if (parent == null) throw new IllegalArgumentException("parent required");
        if (Double.isNaN(score)) throw new IllegalArgumentException("score must be a number");
    }
}
