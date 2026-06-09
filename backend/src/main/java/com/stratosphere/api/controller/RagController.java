package com.stratosphere.api.controller;

import com.stratosphere.api.wrapper.ApiResponse;
import com.stratosphere.application.dto.IngestDocumentRequest;
import com.stratosphere.application.dto.IngestDocumentResponse;
import com.stratosphere.application.dto.RagQueryRequest;
import com.stratosphere.application.dto.RagQueryResponse;
import com.stratosphere.application.dto.RagStatsResponse;
import com.stratosphere.application.service.DocumentIngestionService;
import com.stratosphere.application.service.RagQueryService;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "RAG", description = "Retrieval-augmented generation: ingest documents, ask questions")
@RestController
@RequestMapping("/api/v1/rag")
@RequiredArgsConstructor
public class RagController {

    private final DocumentIngestionService ingestionService;
    private final RagQueryService queryService;

    @Operation(summary = "Ingest a single document. Chunks, embeds, and indexes it.")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER')")
    @PostMapping("/documents")
    public ResponseEntity<ApiResponse<IngestDocumentResponse>> ingest(
            @Valid @RequestBody IngestDocumentRequest request) {
        IngestDocumentResponse result = ingestionService.ingest(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(result, "Document ingested"));
    }

    @Operation(summary = "Ask a natural-language question over indexed documents.")
    @RateLimiter(name = "authEndpoints")
    @PostMapping("/query")
    public ResponseEntity<ApiResponse<RagQueryResponse>> query(
            @Valid @RequestBody RagQueryRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(queryService.query(request)));
    }

    @Operation(summary = "Snapshot of index size + active embedding / chat models.")
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<RagStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.ok(queryService.stats()));
    }
}
