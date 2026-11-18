package com.arktall.rh.identity.person;

public class EmailAlreadyInUseException extends RuntimeException {

    public EmailAlreadyInUseException(String email) {
        super("E-mail already in use: " + email);
    }
}
