package com.arktall.admission.web.dto;

import com.arktall.admission.AdmissionItem.SubmittedBy;
import com.arktall.admission.ItemStatus;
import com.arktall.admission.requirement.FormCode;
import com.arktall.admission.requirement.RequirementKind;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ItemResponse(UUID id, String code, String label, String helpText, RequirementKind kind,
                           FormCode formCode, boolean required, ItemStatus status, String returnComment,
                           String waiveReason, Instant submittedAt, Instant reviewedAt, Instant acknowledgedAt,
                           List<DocumentResponse> documents, String returnDraft, SubmittedBy submittedBy,
                           boolean awaitingSignature) {
}
