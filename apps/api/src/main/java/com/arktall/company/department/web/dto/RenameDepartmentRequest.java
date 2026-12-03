package com.arktall.company.department.web.dto;

import jakarta.validation.constraints.NotBlank;

public record RenameDepartmentRequest(@NotBlank String name) {
}
