package com.arktall.rh.membership.membership;

import java.util.UUID;

public class DepartmentManagerAlreadyAssignedException extends RuntimeException {

    public DepartmentManagerAlreadyAssignedException(UUID departmentId, UUID membershipId) {
        super("Membership " + membershipId + " is already an active manager of department " + departmentId);
    }
}
