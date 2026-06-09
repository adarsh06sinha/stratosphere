package com.stratosphere.domain.rag;

import java.time.Instant;
import java.util.Map;

/**
 * A source document that will be chunked, embedded, and indexed.
 * Treated as immutable once ingested — re-ingestion produces a new id.
 *
 * <p>{@code metadata} is intentionally a free-form map. Convention:
 * Confluence pages set {@code spaceKey}, {@code pageId}; GitHub repos
 * set {@code repo}, {@code path}, {@code sha}.
 */
public record Document(
        DocumentId id,
        DocumentSource source,
        String title,
        String url,
        String content,
        Map<String, String> metadata,
        Instant ingestedAt
) {

    public Document {
        if (id == null) throw new IllegalArgumentException("id required");
        if (source == null) throw new IllegalArgumentException("source required");
        if (title == null || title.isBlank()) throw new IllegalArgumentException("title required");
        if (content == null || content.isBlank()) throw new IllegalArgumentException("content required");
        if (metadata == null) metadata = Map.of();
        if (ingestedAt == null) ingestedAt = Instant.now();
    }
}
