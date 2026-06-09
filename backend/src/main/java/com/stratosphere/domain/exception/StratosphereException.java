package com.stratosphere.domain.exception;

/**
 * Base type for all domain/application errors. Carries a machine-readable
 * code so the API layer can map to a stable JSON envelope without
 * leaking implementation details.
 */
public abstract class StratosphereException extends RuntimeException {
    private final String code;

    protected StratosphereException(String code, String message) {
        super(message);
        this.code = code;
    }

    protected StratosphereException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
