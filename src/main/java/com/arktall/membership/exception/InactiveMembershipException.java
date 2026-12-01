package com.arktall.membership.exception;

import java.util.UUID;

public class InactiveMembershipException extends RuntimeException {

    public InactiveMembershipException(UUID membershipId) {
        super("Membership is not active: " + membershipId);
    }
}
