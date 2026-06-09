package com.stratosphere.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RagQueryRequest(
        @NotBlank @Size(min = 3, max = 2000) String question,
        @Min(1) @Max(20) Integer topK,
        Double minScore
) {
    public int topKOrDefault() {
        return topK == null ? 5 : topK;
    }

    public double minScoreOrDefault() {
        return minScore == null ? 0.0 : minScore;
    }
}
