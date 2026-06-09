package com.stratosphere.application.port;

import com.stratosphere.domain.rag.Embedding;

import java.util.List;

/**
 * Outbound port for turning text into vector embeddings.
 *
 * <p>Adapters: {@code HashingEmbeddingProvider} (default, deterministic,
 * zero external deps); future {@code OpenAIEmbeddingProvider} or
 * {@code HuggingFaceEmbeddingProvider} can drop in by implementing
 * this interface and being marked {@code @Primary}.
 */
public interface EmbeddingProvider {

    /** All embeddings from this provider have this dimension. */
    int dimension();

    /** Embed a single text. */
    Embedding embed(String text);

    /**
     * Embed many texts in one call. Default implementation calls
     * {@link #embed(String)} per item; override in adapters that
     * support real batching (OpenAI does).
     */
    default List<Embedding> embedAll(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }

    /** Stable identifier used in logs and metrics. */
    String modelId();
}
