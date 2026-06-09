package com.stratosphere.unit;

import com.stratosphere.application.service.DocumentChunker;
import com.stratosphere.domain.rag.Document;
import com.stratosphere.domain.rag.DocumentChunk;
import com.stratosphere.domain.rag.DocumentId;
import com.stratosphere.domain.rag.DocumentSource;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentChunkerTest {

    @Test
    void produces_single_chunk_for_short_document() {
        DocumentChunker chunker = DocumentChunker.defaults();
        Document doc = docOf("Short content that fits into a single window.");
        List<DocumentChunk> chunks = chunker.chunk(doc);
        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).text()).isEqualTo("Short content that fits into a single window.");
        assertThat(chunks.get(0).ordinal()).isZero();
    }

    @Test
    void splits_long_content_across_multiple_chunks() {
        DocumentChunker chunker = new DocumentChunker(50, 5);  // small windows for testing
        String para = "x".repeat(180);  // each paragraph alone exceeds the window
        Document doc = docOf(para + "\n\n" + para + "\n\n" + para);
        List<DocumentChunk> chunks = chunker.chunk(doc);
        assertThat(chunks.size()).isGreaterThanOrEqualTo(3);
        for (int i = 0; i < chunks.size(); i++) {
            assertThat(chunks.get(i).ordinal()).isEqualTo(i);
            assertThat(chunks.get(i).text()).isNotBlank();
        }
    }

    @Test
    void preserves_paragraph_boundaries_when_possible() {
        DocumentChunker chunker = new DocumentChunker(100, 10);
        Document doc = docOf("Para one is short.\n\nPara two is also short.");
        List<DocumentChunk> chunks = chunker.chunk(doc);
        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).text()).contains("Para one").contains("Para two");
    }

    @Test
    void rejects_invalid_constructor_args() {
        assertThatThrownBy(() -> new DocumentChunker(0, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DocumentChunker(10, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DocumentChunker(10, -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hard_splits_oversized_paragraph() {
        DocumentChunker chunker = new DocumentChunker(20, 4);
        String monster = "a".repeat(500);   // one paragraph, way over target
        Document doc = docOf(monster);
        List<DocumentChunk> chunks = chunker.chunk(doc);
        assertThat(chunks.size()).isGreaterThan(1);
        assertThat(chunks.stream().mapToInt(c -> c.text().length()).sum()).isGreaterThanOrEqualTo(monster.length());
    }

    private static Document docOf(String content) {
        return new Document(
                DocumentId.newId(),
                DocumentSource.LOCAL,
                "Test doc",
                "https://example/test",
                content,
                Map.of(),
                null
        );
    }
}
