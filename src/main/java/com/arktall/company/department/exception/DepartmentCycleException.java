package com.arktall.company.department.exception;

import java.util.UUID;

public class DepartmentCycleException extends RuntimeException {

    public DepartmentCycleException(UUID departmentId) {
        super("Setting this parent would create a cycle involving department: " + departmentId);
    }
}
