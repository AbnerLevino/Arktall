package com.arktall.company.web.dto;

import com.arktall.company.CompanyStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ChangeCompanyStatusRequest(@NotNull CompanyStatus status, @NotBlank String reason) {
}
