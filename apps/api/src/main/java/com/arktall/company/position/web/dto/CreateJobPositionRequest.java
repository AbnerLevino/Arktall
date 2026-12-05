package com.arktall.company.position.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateJobPositionRequest(@NotBlank @Size(max = 120) String name, @Size(max = 80) String family) {
}
