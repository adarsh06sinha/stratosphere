package com.stratosphere.domain.exception;

public class DuplicateResourceException extends StratosphereException {
    public DuplicateResourceException(String resource, String field, String value) {
        super("DUPLICATE_RESOURCE",
              "%s with %s='%s' already exists".formatted(resource, field, value));
    }
}
