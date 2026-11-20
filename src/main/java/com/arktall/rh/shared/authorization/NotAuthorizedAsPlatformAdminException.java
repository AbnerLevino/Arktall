package com.arktall.rh.shared.authorization;

import java.util.UUID;

public class NotAuthorizedAsPlatformAdminException extends RuntimeException {

    public NotAuthorizedAsPlatformAdminException(UUID personId) {
        super("Person is not an active platform admin: " + personId);
    }
}
