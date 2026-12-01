package com.arktall.company.web.dto;

import com.arktall.company.CompanyStatus;

import java.time.Instant;
import java.util.UUID;

public record StatusChangeResponse(UUID id, CompanyStatus fromStatus, CompanyStatus toStatus, String reason,
                                   UUID changedByPlatformAdminId, Instant changedAt) {
}
