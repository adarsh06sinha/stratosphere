package com.stratosphere.domain.rag;

/**
 * A dense vector representation of a chunk's text.
 *
 * <p>Stored as a float[] so we can swap embedding models freely - the
 * vector store only needs to know the dimension matches at query time.
 */
public record Embedding(float[] vector) {

    public Embedding {
        if (vector == null || vector.length == 0) {
            throw new IllegalArgumentException("Embedding vector cannot be empty");
        }
    }

    public int dimension() {
        return vector.length;
    }

    /**
     * Cosine similarity between two embeddings.
     * Both vectors are assumed to be the same dimension; throws otherwise.
     * Returns a value in [-1.0, 1.0] where 1.0 means identical direction.
     */
    public static double cosineSimilarity(Embedding a, Embedding b) {
        if (a.dimension() != b.dimension()) {
            throw new IllegalArgumentException(
                    "Dimension mismatch: %d vs %d".formatted(a.dimension(), b.dimension()));
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.vector.length; i++) {
            dot += a.vector[i] * b.vector[i];
            normA += a.vector[i] * a.vector[i];
            normB += b.vector[i] * b.vector[i];
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
