package com.arktall.rh.membership.membership;

import java.util.UUID;

public class ManagerRoleRequiredException extends RuntimeException {

    public ManagerRoleRequiredException(UUID membershipId) {
        super("Membership must have role MANAGER to manage a department: " + membershipId);
    }
}
