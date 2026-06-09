package com.stratosphere.domain.exception;

public class InvalidTokenException extends StratosphereException {
    public InvalidTokenException(String reason) {
        super("INVALID_TOKEN", reason);
    }
}
