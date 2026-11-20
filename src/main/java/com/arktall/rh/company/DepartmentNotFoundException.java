package com.arktall.rh.company;

import java.util.UUID;

public class DepartmentNotFoundException extends RuntimeException {

    public DepartmentNotFoundException(UUID departmentId) {
        super("Department not found: " + departmentId);
    }
}
