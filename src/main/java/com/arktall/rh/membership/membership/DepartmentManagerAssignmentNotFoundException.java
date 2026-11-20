package com.arktall.rh.membership.membership;

import java.util.UUID;

public class DepartmentManagerAssignmentNotFoundException extends RuntimeException {

    public DepartmentManagerAssignmentNotFoundException(UUID departmentId, UUID membershipId) {
        super("No active manager assignment for department " + departmentId + " and membership " + membershipId);
    }
}
