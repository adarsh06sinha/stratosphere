package com.stratosphere.unit;

import com.stratosphere.domain.rag.Embedding;
import com.stratosphere.infrastructure.rag.HashingEmbeddingProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HashingEmbeddingProviderTest {

    private HashingEmbeddingProvider provider;

    @BeforeEach
    void setUp() {
        provider = new HashingEmbeddingProvider();
    }

    @Test
    void produces_vectors_of_the_advertised_dimension() {
        Embedding e = provider.embed("any text");
        assertThat(e.dimension()).isEqualTo(provider.dimension());
    }

    @Test
    void is_deterministic_for_identical_input() {
        Embedding a = provider.embed("authentication uses JWT");
        Embedding b = provider.embed("authentication uses JWT");
        assertThat(Embedding.cosineSimilarity(a, b)).isEqualTo(1.0);
    }

    @Test
    void identical_self_similarity_is_one() {
        Embedding e = provider.embed("Stratosphere caches in Redis");
        assertThat(Embedding.cosineSimilarity(e, e)).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void overlapping_vocabulary_scores_higher_than_disjoint() {
        Embedding query    = provider.embed("how does authentication work in stratosphere");
        Embedding similar  = provider.embed("authentication in stratosphere is built on JWT tokens");
        Embedding unrelated = provider.embed("the quick brown fox jumps over the lazy dog");

        double simScore = Embedding.cosineSimilarity(query, similar);
        double disScore = Embedding.cosineSimilarity(query, unrelated);

        assertThat(simScore).isGreaterThan(disScore);
        assertThat(simScore).isGreaterThan(0.0);
    }

    @Test
    void empty_text_returns_zero_vector_safely() {
        Embedding e = provider.embed("");
        assertThat(e.dimension()).isEqualTo(provider.dimension());
        // Cosine with zero vector is defined as 0 to avoid NaN
        assertThat(Embedding.cosineSimilarity(e, e)).isEqualTo(0.0);
    }

    @Test
    void model_id_is_stable_and_non_blank() {
        assertThat(provider.modelId()).isNotBlank();
    }
}
