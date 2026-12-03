package com.arktall.platform.exception;

import java.util.UUID;

public class PersonAlreadyPlatformAdminException extends RuntimeException {

    public PersonAlreadyPlatformAdminException(UUID personId) {
        super("Person is already an active platform admin: " + personId);
    }
}
