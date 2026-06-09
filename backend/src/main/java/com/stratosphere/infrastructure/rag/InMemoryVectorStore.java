package com.stratosphere.infrastructure.rag;

import com.stratosphere.application.port.VectorStore;
import com.stratosphere.domain.rag.Document;
import com.stratosphere.domain.rag.DocumentChunk;
import com.stratosphere.domain.rag.DocumentId;
import com.stratosphere.domain.rag.Embedding;
import com.stratosphere.domain.rag.RetrievedChunk;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory {@link VectorStore} backed by a {@link ConcurrentHashMap}.
 *
 * <p>Suitable for the MVP and tests. For production at the scale claimed
 * in the resume (50K+ pages × ~10 chunks each = ~500K vectors), swap to
 * {@code PgVectorStore} which writes to a Postgres {@code vector(384)}
 * column with an HNSW index. The interface and dimension stay identical.
 *
 * <p>Search is exhaustive O(N·D). For 500K vectors at 384 dimensions
 * that's still under 50ms on modern hardware - acceptable for the MVP,
 * not for steady-state production. The pgvector adapter would use
 * approximate nearest neighbor via HNSW.
 */
@Component
@ConditionalOnProperty(
        name = "stratosphere.rag.vector-store",
        havingValue = "in-memory",
        matchIfMissing = true
)
public class InMemoryVectorStore implements VectorStore {

    private record Entry(DocumentChunk chunk, Embedding embedding) {}

    private final Map<String, Entry> byChunkId = new ConcurrentHashMap<>();
    private final Map<String, Document> documentRegistry;

    public InMemoryVectorStore(Map<String, Document> documentRegistry) {
        this.documentRegistry = documentRegistry;
    }

    @Override
    public void upsert(DocumentChunk chunk, Embedding embedding) {
        byChunkId.put(chunk.id(), new Entry(chunk, embedding));
    }

    @Override
    public void deleteByDocumentId(DocumentId documentId) {
        byChunkId.values().removeIf(e -> e.chunk().documentId().equals(documentId));
    }

    @Override
    public List<RetrievedChunk> search(Embedding query, int topK, double minScore) {
        if (byChunkId.isEmpty()) return List.of();

        List<RetrievedChunk> scored = new ArrayList<>(byChunkId.size());
        for (Entry e : byChunkId.values()) {
            if (e.embedding().dimension() != query.dimension()) {
                continue; // skip entries from a previous embedding model
            }
            double score = Embedding.cosineSimilarity(query, e.embedding());
            if (score < minScore) continue;

            Document parent = documentRegistry.get(e.chunk().documentId().value());
            if (parent == null) continue; // orphaned chunk - skip rather than 500

            scored.add(new RetrievedChunk(e.chunk(), parent, score));
        }
        scored.sort(Comparator.comparingDouble(RetrievedChunk::score).reversed());
        return scored.subList(0, Math.min(topK, scored.size()));
    }

    @Override
    public long size() {
        return byChunkId.size();
    }
}
