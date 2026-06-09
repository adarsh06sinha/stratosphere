package com.stratosphere.infrastructure.rag;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stratosphere.application.port.DocumentSource;
import com.stratosphere.domain.rag.Document;
import com.stratosphere.domain.rag.DocumentId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Stub {@link DocumentSource} that loads sample Confluence and GitHub
 * documents from classpath fixtures. Used to populate the vector store
 * with realistic content at startup so the API works out of the box.
 *
 * <p>Each fixture file is a single JSON document on disk:
 * <pre>
 * {
 *   "source": "CONFLUENCE",
 *   "title":  "How auth works",
 *   "url":    "https://confluence.example/x/abc",
 *   "metadata": { "spaceKey": "ENG" },
 *   "content": "...markdown or plain text..."
 * }
 * </pre>
 *
 * <p>To replace with the real thing, implement
 * {@code ConfluenceDocumentSource} against the Confluence REST API
 * and {@code GitHubDocumentSource} against the GitHub GraphQL API.
 */
@Slf4j
@Component
public class FixtureDocumentSource implements DocumentSource {

    private static final String FIXTURE_PATTERN = "classpath:fixtures/rag/*.json";

    private final ObjectMapper mapper;

    public FixtureDocumentSource(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public String sourceName() {
        return "fixture";
    }

    @Override
    public List<Document> fetch() {
        List<Document> docs = new ArrayList<>();
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources(FIXTURE_PATTERN);
            for (Resource r : resources) {
                try (InputStream in = r.getInputStream()) {
                    docs.add(parseDocument(in));
                } catch (Exception e) {
                    log.warn("Skipping malformed fixture '{}': {}", r.getFilename(), e.getMessage());
                }
            }
        } catch (IOException e) {
            log.warn("Could not enumerate RAG fixtures: {}", e.getMessage());
        }
        log.info("FixtureDocumentSource loaded {} document(s)", docs.size());
        return docs;
    }

    private Document parseDocument(InputStream in) throws IOException {
        Map<String, Object> json = mapper.readValue(in, Map.class);
        @SuppressWarnings("unchecked")
        Map<String, String> metadata = (Map<String, String>) json.getOrDefault("metadata", Map.of());
        return new Document(
                DocumentId.newId(),
                com.stratosphere.domain.rag.DocumentSource.valueOf((String) json.get("source")),
                (String) json.get("title"),
                (String) json.getOrDefault("url", ""),
                (String) json.get("content"),
                metadata,
                Instant.now()
        );
    }
}
