package com.arktall.rh.shared.authorization;

public class MissingOrInvalidAccessTokenException extends RuntimeException {

    public MissingOrInvalidAccessTokenException() {
        super("Missing or invalid access token");
    }
}
