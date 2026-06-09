package com.stratosphere.application.port;

import com.stratosphere.domain.rag.RetrievedChunk;

import java.util.List;

/**
 * Outbound port for chat completion / answer synthesis.
 *
 * <p>Adapters: {@code EchoChatCompletionProvider} (default, formats the
 * retrieved chunks deterministically — no LLM call, no cost); future
 * {@code OpenAIChatCompletionProvider} or {@code AnthropicChatCompletionProvider}
 * call the real APIs.
 */
public interface ChatCompletionProvider {

    /** Stable identifier used in logs, metrics, and response metadata. */
    String modelId();

    /**
     * Synthesize an answer given a user question and the retrieved context.
     * Implementations must be deterministic when their underlying model is
     * — the echo adapter is, OpenAI is not unless temperature=0.
     */
    String complete(String question, List<RetrievedChunk> context);
}
