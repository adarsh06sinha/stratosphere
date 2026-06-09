package com.stratosphere.application.dto;

public record TokenPair(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds
) {
    public static TokenPair bearer(String access, String refresh, long expiresInSeconds) {
        return new TokenPair(access, refresh, "Bearer", expiresInSeconds);
    }
}
