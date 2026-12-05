package com.arktall.admission.web.dto;

import com.arktall.admission.AdmissionStatus;
import com.arktall.admission.Progress;
import com.arktall.membership.contract.EmploymentType;

import java.time.LocalDate;
import java.util.UUID;

public record SummaryResponse(UUID id, String inviteeName, String jobTitle, EmploymentType employmentType,
                              UUID departmentId, LocalDate startDate, AdmissionStatus status, Progress progress,
                              boolean startsSoonWithPending, UUID groupId) {
}
