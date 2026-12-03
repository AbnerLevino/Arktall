package com.arktall.company.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateCompanyRequest(@NotBlank String legalName, String tradeName, @NotBlank String taxId) {
}
