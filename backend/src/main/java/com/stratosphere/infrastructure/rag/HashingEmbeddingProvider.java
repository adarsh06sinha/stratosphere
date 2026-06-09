package com.stratosphere.infrastructure.rag;

import com.stratosphere.application.port.EmbeddingProvider;
import com.stratosphere.domain.rag.Embedding;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Pattern;

/**
 * Deterministic, zero-dependency embedding provider used as the default
 * implementation of {@link EmbeddingProvider}.
 *
 * <p><b>How it works.</b> Each token in the input text is hashed (SHA-256)
 * and the resulting bytes deterministically project into a fixed-dimension
 * float vector. The vector is L2-normalized so cosine similarity reduces
 * to a dot product in [0, 1].
 *
 * <p>This is <b>NOT a state-of-the-art semantic embedding</b> - it's a
 * lexical proxy. Two texts that share many tokens get high similarity;
 * paraphrases with no overlapping vocabulary get low similarity. That's
 * good enough to demonstrate the end-to-end pipeline, run fast tests,
 * and produce honest cosine scores in [0, 1].
 *
 * <p>To upgrade: implement {@link EmbeddingProvider} with the OpenAI or
 * HuggingFace API and mark that bean {@code @Primary}, or override
 * {@code stratosphere.rag.embedding-provider=openai} once that adapter ships.
 */
@Component
@ConditionalOnProperty(
        name = "stratosphere.rag.embedding-provider",
        havingValue = "hashing",
        matchIfMissing = true
)
public class HashingEmbeddingProvider implements EmbeddingProvider {

    private static final int DIMENSION = 384;     // matches all-MiniLM-L6-v2 for easy swap
    private static final String MODEL_ID = "hashing-v1@384d";
    private static final Pattern TOKEN_SPLIT = Pattern.compile("[^\\p{L}\\p{Nd}]+");

    @Override
    public int dimension() {
        return DIMENSION;
    }

    @Override
    public String modelId() {
        return MODEL_ID;
    }

    @Override
    public Embedding embed(String text) {
        if (text == null || text.isBlank()) {
            // Return a zero vector - vector store will give it score 0.
            return new Embedding(new float[DIMENSION]);
        }
        float[] vec = new float[DIMENSION];
        String[] tokens = TOKEN_SPLIT.split(text.toLowerCase());
        for (String raw : tokens) {
            if (raw.isBlank()) continue;
            project(raw, vec);
        }
        normalize(vec);
        return new Embedding(vec);
    }

    /**
     * Spread each token's SHA-256 across the dimension using a +1/-1
     * sign-and-bin scheme. This is a stripped-down "feature hashing"
     * (a.k.a. hashing trick) commonly used in classical NLP pipelines.
     */
    private static void project(String token, float[] sink) {
        byte[] digest = sha256(token);
        for (int i = 0; i < digest.length; i++) {
            int index = Math.floorMod((digest[i] & 0xff) | ((digest[(i + 1) % digest.length] & 0xff) << 8), sink.length);
            float sign = ((digest[i] & 0x01) == 0) ? 1.0f : -1.0f;
            sink[index] += sign;
        }
    }

    private static void normalize(float[] v) {
        double norm = 0.0;
        for (float x : v) norm += x * x;
        if (norm == 0.0) return;
        float scale = (float) (1.0 / Math.sqrt(norm));
        for (int i = 0; i < v.length; i++) v[i] *= scale;
    }

    private static byte[] sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
