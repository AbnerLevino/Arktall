package com.arktall.core.document.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LegalHoldRequest(@NotNull Boolean hold, @NotBlank @Size(max = 500) String reason) {
}
