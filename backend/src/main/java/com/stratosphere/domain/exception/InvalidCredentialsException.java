package com.stratosphere.domain.exception;

public class InvalidCredentialsException extends StratosphereException {
    public InvalidCredentialsException() {
        super("INVALID_CREDENTIALS", "Email or password is incorrect");
    }
}
