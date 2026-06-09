package com.stratosphere.application.service;

import com.stratosphere.application.dto.IngestDocumentRequest;
import com.stratosphere.application.dto.IngestDocumentResponse;
import com.stratosphere.application.port.DocumentSource;
import com.stratosphere.application.port.EmbeddingProvider;
import com.stratosphere.application.port.VectorStore;
import com.stratosphere.domain.rag.Document;
import com.stratosphere.domain.rag.DocumentChunk;
import com.stratosphere.domain.rag.DocumentId;
import com.stratosphere.domain.rag.Embedding;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ingestion pipeline: validate → chunk → embed → upsert.
 * Stateless. All collaborators are injected.
 */
@Slf4j
@Service
public class DocumentIngestionService {

    private final EmbeddingProvider embeddingProvider;
    private final VectorStore vectorStore;
    private final DocumentChunker chunker;
    private final Map<String, Document> documentRegistry;
    private final Timer ingestionTimer;

    public DocumentIngestionService(EmbeddingProvider embeddingProvider,
                                    VectorStore vectorStore,
                                    Map<String, Document> documentRegistry,
                                    MeterRegistry meterRegistry) {
        this.embeddingProvider = embeddingProvider;
        this.vectorStore = vectorStore;
        this.chunker = DocumentChunker.defaults();
        this.documentRegistry = documentRegistry;
        this.ingestionTimer = Timer.builder("stratosphere.rag.ingestion")
                .description("RAG document ingestion latency")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);
    }

    public IngestDocumentResponse ingest(IngestDocumentRequest request) {
        long start = System.nanoTime();
        Document document = new Document(
                DocumentId.newId(),
                request.source(),
                request.title(),
                request.url(),
                request.content(),
                request.metadata() == null ? Map.of() : request.metadata(),
                Instant.now()
        );

        List<DocumentChunk> chunks = chunker.chunk(document);
        if (chunks.isEmpty()) {
            log.warn("Document '{}' produced zero chunks — refusing to index", document.title());
            return new IngestDocumentResponse(document.id().value(), 0, 0L);
        }

        List<String> texts = chunks.stream().map(DocumentChunk::text).toList();
        List<Embedding> embeddings = embeddingProvider.embedAll(texts);
        vectorStore.upsertAll(chunks, embeddings);
        documentRegistry.put(document.id().value(), document);

        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;
        ingestionTimer.record(java.time.Duration.ofMillis(elapsedMillis));

        log.info("Ingested '{}' from {} — {} chunks in {} ms",
                document.title(), document.source(), chunks.size(), elapsedMillis);
        return new IngestDocumentResponse(document.id().value(), chunks.size(), elapsedMillis);
    }

    /**
     * Convenience for "ingest every doc this source can produce".
     * Used by the bootstrap loader at startup to populate the index
     * from fixtures, and by the optional sync job in production.
     */
    public int ingestFromSource(DocumentSource source) {
        List<Document> docs = source.fetch();
        for (Document doc : docs) {
            // Reuse the same path so chunking + embedding + metrics are consistent.
            ingest(new IngestDocumentRequest(
                    doc.source(), doc.title(), doc.url(), doc.content(),
                    new HashMap<>(doc.metadata())));
        }
        log.info("Bulk-ingested {} documents from source '{}'", docs.size(), source.sourceName());
        return docs.size();
    }
}
