package com.arktall.company.web.dto;

import com.arktall.company.CompanyStatus;

import java.time.Instant;
import java.util.UUID;

public record CompanyResponse(UUID id, String legalName, String tradeName, String taxId, CompanyStatus status,
                               Instant createdAt, Instant updatedAt) {
}
