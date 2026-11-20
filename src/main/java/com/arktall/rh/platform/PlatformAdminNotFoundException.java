package com.arktall.rh.platform;

import java.util.UUID;

public class PlatformAdminNotFoundException extends RuntimeException {

    public PlatformAdminNotFoundException(UUID personId) {
        super("No active platform admin for person: " + personId);
    }
}
