package com.stratosphere.application.port;

import com.stratosphere.domain.rag.DocumentChunk;
import com.stratosphere.domain.rag.DocumentId;
import com.stratosphere.domain.rag.Embedding;
import com.stratosphere.domain.rag.RetrievedChunk;

import java.util.List;

/**
 * Outbound port for persisting and searching chunk embeddings.
 *
 * <p>Adapters: {@code InMemoryVectorStore} (default, suitable for
 * MVP and tests); future {@code PgVectorStore} can store embeddings
 * in a Postgres {@code vector} column and use HNSW indexes.
 */
public interface VectorStore {

    /** Persist a chunk + its embedding. Implementations should be idempotent on chunk id. */
    void upsert(DocumentChunk chunk, Embedding embedding);

    /** Bulk variant. Default implementation loops; pgvector adapter should use COPY. */
    default void upsertAll(List<DocumentChunk> chunks, List<Embedding> embeddings) {
        if (chunks.size() != embeddings.size()) {
            throw new IllegalArgumentException("chunks and embeddings size mismatch");
        }
        for (int i = 0; i < chunks.size(); i++) {
            upsert(chunks.get(i), embeddings.get(i));
        }
    }

    /** Remove every chunk that belongs to a given document. */
    void deleteByDocumentId(DocumentId documentId);

    /**
     * Top-k nearest neighbors by cosine similarity, optionally filtered
     * to a minimum score threshold. Implementations must return results
     * ordered by descending score.
     */
    List<RetrievedChunk> search(Embedding query, int topK, double minScore);

    /** How many chunks are currently indexed. Used for metrics + dashboards. */
    long size();
}
