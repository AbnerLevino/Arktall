package com.arktall.rh.membership.membership;

import java.util.UUID;

public class MembershipNotFoundException extends RuntimeException {

    public MembershipNotFoundException(UUID membershipId) {
        super("Membership not found: " + membershipId);
    }
}
