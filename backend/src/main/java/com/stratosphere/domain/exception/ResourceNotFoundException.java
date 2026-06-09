package com.stratosphere.domain.exception;

public class ResourceNotFoundException extends StratosphereException {
    public ResourceNotFoundException(String resource, String identifier) {
        super("RESOURCE_NOT_FOUND",
              "%s with identifier '%s' was not found".formatted(resource, identifier));
    }
}
