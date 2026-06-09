package com.stratosphere.application.port;

import com.stratosphere.domain.rag.Document;

import java.util.List;

/**
 * Outbound port for crawling an external knowledge source.
 *
 * <p>Adapters: {@code FixtureDocumentSource} (default, loads sample
 * Confluence + GitHub docs from classpath); future {@code ConfluenceSource}
 * (REST v2 API) and {@code GitHubSource} (GraphQL + raw blob fetch).
 *
 * <p>Every adapter advertises its {@code sourceName()} so the orchestrator
 * can pick which one to run by config without compile-time coupling.
 */
public interface DocumentSource {

    /** Lower-case identifier - "confluence", "github", "fixture". */
    String sourceName();

    /** Pull the latest snapshot. Implementations should be resumable for real crawlers. */
    List<Document> fetch();
}
