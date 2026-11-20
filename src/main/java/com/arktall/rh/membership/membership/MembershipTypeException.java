package com.arktall.rh.membership.membership;

import java.util.UUID;

public class MembershipTypeException extends RuntimeException {

    public MembershipTypeException(UUID membershipId, String reason) {
        super("Membership " + membershipId + " has the wrong type for this operation: " + reason);
    }
}
