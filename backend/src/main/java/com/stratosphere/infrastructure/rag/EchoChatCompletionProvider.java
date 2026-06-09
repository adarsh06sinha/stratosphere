package com.stratosphere.infrastructure.rag;

import com.stratosphere.application.port.ChatCompletionProvider;
import com.stratosphere.domain.rag.RetrievedChunk;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Default {@link ChatCompletionProvider} that synthesizes a deterministic
 * answer by composing the retrieved chunks. No LLM call. No API key. No cost.
 *
 * <p>The format mirrors what a tuned RAG prompt would produce against
 * GPT-4o-mini: a short summary line followed by numbered source snippets.
 * Drop in an {@code OpenAiChatCompletionProvider} (~30 lines using
 * Spring AI or the official client) and this stub steps aside via
 * {@code stratosphere.rag.chat-provider=openai}.
 */
@Component
@ConditionalOnProperty(
        name = "stratosphere.rag.chat-provider",
        havingValue = "echo",
        matchIfMissing = true
)
public class EchoChatCompletionProvider implements ChatCompletionProvider {

    private static final String MODEL_ID = "echo-stub@v1";

    @Override
    public String modelId() {
        return MODEL_ID;
    }

    @Override
    public String complete(String question, List<RetrievedChunk> context) {
        if (context.isEmpty()) {
            return "I couldn't find anything relevant in the knowledge base for: \""
                    + question
                    + "\". Try rephrasing or check the document index.";
        }

        StringBuilder out = new StringBuilder(512);
        out.append("Based on ").append(context.size()).append(" matching source(s), here is what I found for \"")
                .append(question).append("\":\n\n");

        String snippets = IntStream.range(0, context.size())
                .mapToObj(i -> {
                    RetrievedChunk c = context.get(i);
                    String snippet = c.chunk().text().strip()
                            .replaceAll("\\s+", " ");
                    if (snippet.length() > 280) snippet = snippet.substring(0, 280).strip() + "…";
                    return "  [%d] %s - %s (score=%.3f)\n      %s".formatted(
                            i + 1,
                            c.parent().source(),
                            c.parent().title(),
                            c.score(),
                            snippet);
                })
                .collect(Collectors.joining("\n\n"));
        out.append(snippets);
        out.append("\n\n(Answer synthesized by stub - wire up a real LLM provider in production.)");
        return out.toString();
    }
}
