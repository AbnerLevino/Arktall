package com.arktall.company.department.web.dto;

import java.util.UUID;

public record DepartmentResponse(UUID id, UUID companyId, String name, UUID parentDepartmentId) {
}
