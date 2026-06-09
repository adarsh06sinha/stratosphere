package com.stratosphere.unit;

import com.stratosphere.application.port.ChatCompletionProvider;
import com.stratosphere.application.port.EmbeddingProvider;
import com.stratosphere.application.port.VectorStore;
import com.stratosphere.application.service.DocumentChunker;
import com.stratosphere.application.service.DocumentIngestionService;
import com.stratosphere.application.service.RagQueryService;
import com.stratosphere.application.dto.IngestDocumentRequest;
import com.stratosphere.application.dto.RagQueryRequest;
import com.stratosphere.application.dto.RagQueryResponse;
import com.stratosphere.domain.rag.Document;
import com.stratosphere.domain.rag.DocumentSource;
import com.stratosphere.infrastructure.rag.EchoChatCompletionProvider;
import com.stratosphere.infrastructure.rag.HashingEmbeddingProvider;
import com.stratosphere.infrastructure.rag.InMemoryVectorStore;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end RAG pipeline test using only the in-process default adapters.
 * No Spring context, no Postgres, no LLM - but the full flow runs:
 * chunk → embed → upsert → query → embed → cosine-search → echo-complete.
 */
class RagPipelineTest {

    private DocumentIngestionService ingestion;
    private RagQueryService query;
    private VectorStore vectorStore;

    @BeforeEach
    void setUp() {
        Map<String, Document> registry = new ConcurrentHashMap<>();
        EmbeddingProvider embeddings = new HashingEmbeddingProvider();
        vectorStore = new InMemoryVectorStore(registry);
        ChatCompletionProvider chat = new EchoChatCompletionProvider();
        SimpleMeterRegistry meters = new SimpleMeterRegistry();

        // The ingestion service we want, but we need to set the chunker via reflection-free constructor
        // - the production code already wires DocumentChunker.defaults() inside the service,
        //   so just use the constructor below.
        ingestion = new DocumentIngestionService(embeddings, vectorStore, registry, meters);
        query = new RagQueryService(embeddings, vectorStore, chat, registry, meters);
    }

    @Test
    void chunker_defaults_are_sensible() {
        // Sanity check that defaults can produce non-empty chunks for typical input.
        var chunks = DocumentChunker.defaults().chunk(new Document(
                com.stratosphere.domain.rag.DocumentId.newId(),
                DocumentSource.LOCAL, "T", "u", "Hello world.", Map.of(), null));
        assertThat(chunks).isNotEmpty();
    }

    @Test
    void end_to_end_query_returns_relevant_citation() {
        ingestion.ingest(new IngestDocumentRequest(
                DocumentSource.CONFLUENCE,
                "Auth design",
                "https://x/y",
                "Stratosphere uses JWT for authentication with refresh tokens stored as SHA-256 hashes.",
                Map.of()));
        ingestion.ingest(new IngestDocumentRequest(
                DocumentSource.GITHUB,
                "Frontend README",
                "https://x/z",
                "The Flutter client uses Riverpod for state management and GoRouter for routing.",
                Map.of()));

        assertThat(vectorStore.size()).isGreaterThanOrEqualTo(2);

        RagQueryResponse response = query.query(new RagQueryRequest(
                "how does authentication work with JWT?", 3, 0.0));

        assertThat(response.citations()).isNotEmpty();
        assertThat(response.citations().get(0).title()).isEqualTo("Auth design");
        assertThat(response.citations().get(0).score()).isPositive();
        assertThat(response.answer()).isNotBlank();
        assertThat(response.embeddingModel()).contains("hashing");
        assertThat(response.chatModel()).contains("echo");
    }

    @Test
    void empty_index_returns_no_citations_but_does_not_throw() {
        RagQueryResponse response = query.query(new RagQueryRequest(
                "anything at all", 5, 0.0));
        assertThat(response.citations()).isEmpty();
        assertThat(response.answer()).contains("couldn't find");
    }

    @Test
    void stats_reflects_indexed_content() {
        ingestion.ingest(new IngestDocumentRequest(
                DocumentSource.LOCAL, "Doc", null, "Some content.", Map.of()));
        var stats = query.stats();
        assertThat(stats.indexedChunks()).isGreaterThan(0);
        assertThat(stats.indexedDocuments()).isGreaterThan(0);
        assertThat(stats.embeddingDimension()).isPositive();
    }
}
