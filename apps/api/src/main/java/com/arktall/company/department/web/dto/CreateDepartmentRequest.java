package com.arktall.company.department.web.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record CreateDepartmentRequest(@NotBlank String name, UUID parentDepartmentId) {
}
