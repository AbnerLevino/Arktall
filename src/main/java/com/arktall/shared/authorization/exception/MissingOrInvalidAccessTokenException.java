package com.arktall.shared.authorization.exception;

public class MissingOrInvalidAccessTokenException extends RuntimeException {

    public MissingOrInvalidAccessTokenException() {
        super("Missing or invalid access token");
    }
}
