package com.stratosphere.infrastructure.rag;

import com.stratosphere.domain.rag.Document;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wires the in-memory document registry shared by the RAG ingestion service
 * and the in-memory vector store. Kept as an explicit bean so the registry
 * can be swapped (e.g. by a Postgres-backed implementation) without ripping
 * up the services that read from it.
 */
@Configuration
public class RagConfig {

    @Bean
    public Map<String, Document> ragDocumentRegistry() {
        return new ConcurrentHashMap<>();
    }
}
