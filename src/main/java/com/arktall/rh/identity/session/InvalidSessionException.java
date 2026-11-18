package com.arktall.rh.identity.session;

public class InvalidSessionException extends RuntimeException {

    public InvalidSessionException() {
        super("Invalid or expired refresh token");
    }
}
