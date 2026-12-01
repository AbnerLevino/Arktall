package com.arktall.core.document.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record RetentionResponse(UUID id, UUID membershipId, String documentTypeCode, String policyCode,
                                String legalBasis, String policyStatus, LocalDate documentDate,
                                LocalDate retainUntil, boolean legalHold, Instant disposalEligibleAt,
                                Instant disposedAt) {
}
