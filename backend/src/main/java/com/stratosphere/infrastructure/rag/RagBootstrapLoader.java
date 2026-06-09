package com.stratosphere.infrastructure.rag;

import com.stratosphere.application.port.DocumentSource;
import com.stratosphere.application.service.DocumentIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Bootstrap loader - at application-ready time, pulls every available
 * {@link DocumentSource} and ingests it. Off by default to keep tests
 * deterministic; enable with {@code stratosphere.rag.bootstrap-on-start=true}
 * (the {@code application-local.yml} profile flips it on).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "stratosphere.rag.bootstrap-on-start",
        havingValue = "true"
)
public class RagBootstrapLoader {

    private final List<DocumentSource> sources;
    private final DocumentIngestionService ingestionService;

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if (sources.isEmpty()) {
            log.info("RagBootstrapLoader: no DocumentSource beans registered - skipping");
            return;
        }
        long total = 0;
        for (DocumentSource source : sources) {
            int count = ingestionService.ingestFromSource(source);
            total += count;
            log.info("RagBootstrapLoader: ingested {} doc(s) from '{}'", count, source.sourceName());
        }
        log.info("RagBootstrapLoader: bootstrap complete - {} document(s) indexed", total);
    }
}
