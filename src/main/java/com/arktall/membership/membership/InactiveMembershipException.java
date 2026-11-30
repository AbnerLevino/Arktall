package com.arktall.membership.membership;

import java.util.UUID;

public class InactiveMembershipException extends RuntimeException {

    public InactiveMembershipException(UUID membershipId) {
        super("Membership is not active: " + membershipId);
    }
}
