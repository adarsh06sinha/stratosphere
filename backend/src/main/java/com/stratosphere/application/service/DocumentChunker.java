package com.stratosphere.application.service;

import com.stratosphere.domain.rag.Document;
import com.stratosphere.domain.rag.DocumentChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Splits a {@link Document}'s content into overlapping chunks suitable
 * for embedding.
 *
 * <p>Strategy: paragraph-aware recursive splitter with a soft token cap
 * and a configurable overlap. Approximates the popular LangChain
 * "RecursiveCharacterTextSplitter" behavior in a few dozen lines.
 *
 * <p>Tokens are approximated as 4-char chunks of text (standard rule
 * of thumb for English in OpenAI / Anthropic tokenizers). We don't pull
 * a real BPE tokenizer dependency because for chunking purposes the
 * approximation is well within ±15% of the truth.
 */
public final class DocumentChunker {

    private static final int CHARS_PER_TOKEN_APPROX = 4;

    private final int targetTokens;
    private final int overlapTokens;

    public DocumentChunker(int targetTokens, int overlapTokens) {
        if (targetTokens <= 0) {
            throw new IllegalArgumentException("targetTokens must be positive");
        }
        if (overlapTokens < 0 || overlapTokens >= targetTokens) {
            throw new IllegalArgumentException("overlapTokens must be in [0, targetTokens)");
        }
        this.targetTokens = targetTokens;
        this.overlapTokens = overlapTokens;
    }

    /** Sensible default: 256 token target with 32 token overlap. */
    public static DocumentChunker defaults() {
        return new DocumentChunker(256, 32);
    }

    public List<DocumentChunk> chunk(Document document) {
        List<String> paragraphs = splitParagraphs(document.content());
        List<String> windows = packWindows(paragraphs);

        List<DocumentChunk> chunks = new ArrayList<>(windows.size());
        for (int i = 0; i < windows.size(); i++) {
            String text = windows.get(i);
            chunks.add(new DocumentChunk(
                    document.id().value() + ":" + UUID.randomUUID(),
                    document.id(),
                    i,
                    text,
                    approxTokens(text)
            ));
        }
        return chunks;
    }

    static List<String> splitParagraphs(String content) {
        List<String> out = new ArrayList<>();
        for (String para : content.split("\\n\\s*\\n")) {
            String trimmed = para.strip();
            if (!trimmed.isBlank()) out.add(trimmed);
        }
        return out;
    }

    private List<String> packWindows(List<String> paragraphs) {
        int targetChars = targetTokens * CHARS_PER_TOKEN_APPROX;
        int overlapChars = overlapTokens * CHARS_PER_TOKEN_APPROX;

        List<String> windows = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String para : paragraphs) {
            // If a single paragraph blows the window, hard-split it.
            if (para.length() > targetChars) {
                flush(current, windows);
                hardSplit(para, targetChars, overlapChars, windows);
                continue;
            }
            if (current.length() + para.length() + 2 > targetChars) {
                flush(current, windows);
                // Seed next window with overlap from the previous one.
                if (!windows.isEmpty() && overlapChars > 0) {
                    String prev = windows.get(windows.size() - 1);
                    current.append(prev.substring(Math.max(0, prev.length() - overlapChars)));
                    current.append("\n\n");
                }
            }
            if (current.length() > 0) current.append("\n\n");
            current.append(para);
        }
        flush(current, windows);
        return windows;
    }

    private static void hardSplit(String text, int targetChars, int overlapChars, List<String> sink) {
        int pos = 0;
        while (pos < text.length()) {
            int end = Math.min(text.length(), pos + targetChars);
            sink.add(text.substring(pos, end));
            if (end >= text.length()) break;
            pos = Math.max(pos + 1, end - overlapChars);
        }
    }

    private static void flush(StringBuilder sb, List<String> sink) {
        if (sb.length() > 0) {
            sink.add(sb.toString());
            sb.setLength(0);
        }
    }

    static int approxTokens(String text) {
        return Math.max(1, text.length() / CHARS_PER_TOKEN_APPROX);
    }
}
