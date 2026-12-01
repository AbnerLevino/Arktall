package com.arktall.platform.exception;

import java.util.UUID;

public class PlatformAdminNotFoundException extends RuntimeException {

    public PlatformAdminNotFoundException(UUID personId) {
        super("No active platform admin for person: " + personId);
    }
}
