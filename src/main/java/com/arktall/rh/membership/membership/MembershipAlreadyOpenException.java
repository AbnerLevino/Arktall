package com.arktall.rh.membership.membership;

import java.util.UUID;

public class MembershipAlreadyOpenException extends RuntimeException {

    public MembershipAlreadyOpenException(UUID personId, UUID companyId) {
        super("Person " + personId + " already has an open membership in company " + companyId);
    }
}
