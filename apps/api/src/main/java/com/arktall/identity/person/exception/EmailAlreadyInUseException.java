package com.arktall.identity.person.exception;

public class EmailAlreadyInUseException extends RuntimeException {

    public EmailAlreadyInUseException(String email) {
        super("E-mail already in use: " + email);
    }
}
