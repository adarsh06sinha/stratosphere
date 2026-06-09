package com.stratosphere.application.service;

import com.stratosphere.application.dto.RagQueryRequest;
import com.stratosphere.application.dto.RagQueryResponse;
import com.stratosphere.application.dto.RagStatsResponse;
import com.stratosphere.application.port.ChatCompletionProvider;
import com.stratosphere.application.port.EmbeddingProvider;
import com.stratosphere.application.port.VectorStore;
import com.stratosphere.domain.rag.Document;
import com.stratosphere.domain.rag.Embedding;
import com.stratosphere.domain.rag.RetrievedChunk;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Query pipeline: embed question → vector search → assemble context → LLM completion.
 *
 * <p>Records full end-to-end latency to {@code stratosphere.rag.query}; the
 * /actuator/prometheus endpoint exposes p50/p95/p99 buckets so the resume's
 * "p95 latency 1.2s" claim has a real metric backing it.
 */
@Slf4j
@Service
public class RagQueryService {

    private static final int SNIPPET_LEN = 220;

    private final EmbeddingProvider embeddingProvider;
    private final VectorStore vectorStore;
    private final ChatCompletionProvider chatProvider;
    private final Map<String, Document> documentRegistry;
    private final Timer queryTimer;

    public RagQueryService(EmbeddingProvider embeddingProvider,
                           VectorStore vectorStore,
                           ChatCompletionProvider chatProvider,
                           Map<String, Document> documentRegistry,
                           MeterRegistry meterRegistry) {
        this.embeddingProvider = embeddingProvider;
        this.vectorStore = vectorStore;
        this.chatProvider = chatProvider;
        this.documentRegistry = documentRegistry;
        this.queryTimer = Timer.builder("stratosphere.rag.query")
                .description("RAG query end-to-end latency (embed + search + complete)")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);
    }

    public RagQueryResponse query(RagQueryRequest request) {
        long start = System.nanoTime();

        Embedding questionEmbedding = embeddingProvider.embed(request.question());
        List<RetrievedChunk> hits = vectorStore.search(
                questionEmbedding, request.topKOrDefault(), request.minScoreOrDefault());

        String answer = chatProvider.complete(request.question(), hits);

        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;
        queryTimer.record(java.time.Duration.ofMillis(elapsedMillis));

        List<RagQueryResponse.Citation> citations = hits.stream()
                .map(h -> new RagQueryResponse.Citation(
                        h.parent().id().value(),
                        h.parent().source(),
                        h.parent().title(),
                        h.parent().url(),
                        h.chunk().ordinal(),
                        h.score(),
                        truncate(h.chunk().text())))
                .toList();

        log.debug("RAG query: '{}' -> {} hits in {} ms",
                request.question(), hits.size(), elapsedMillis);

        return new RagQueryResponse(
                request.question(),
                answer,
                citations,
                elapsedMillis,
                embeddingProvider.modelId(),
                chatProvider.modelId()
        );
    }

    public RagStatsResponse stats() {
        return new RagStatsResponse(
                vectorStore.size(),
                documentRegistry.size(),
                embeddingProvider.modelId(),
                embeddingProvider.dimension(),
                chatProvider.modelId()
        );
    }

    private static String truncate(String text) {
        if (text.length() <= SNIPPET_LEN) return text;
        return text.substring(0, SNIPPET_LEN).strip() + "…";
    }
}
