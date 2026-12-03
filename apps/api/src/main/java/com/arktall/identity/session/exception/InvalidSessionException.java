package com.arktall.identity.session.exception;

public class InvalidSessionException extends RuntimeException {

    public InvalidSessionException() {
        super("Invalid or expired refresh token");
    }
}
