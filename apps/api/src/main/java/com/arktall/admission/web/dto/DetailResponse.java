package com.arktall.admission.web.dto;

import com.arktall.admission.AdmissionStatus;
import com.arktall.admission.Journey;
import com.arktall.company.position.JobLevel;
import com.arktall.admission.Progress;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.contract.EmploymentType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DetailResponse(UUID id, String inviteeName, String inviteeEmail, AdmissionStatus status,
                             MembershipRole role, EmploymentType employmentType, String jobTitle,
                             UUID departmentId, UUID managerMembershipId, LocalDate startDate, LocalDate endDate,
                             BigDecimal salaryAmount, BigDecimal weeklyHours, BigDecimal contractValue,
                             String firstDayNotes, Instant createdAt, Instant submittedAt, Instant exportedAt,
                             Instant concludedAt, Instant cancelledAt, String cancelReason,
                             boolean inviteAccepted, Progress progress, List<SectionResponse> sections,
                             InviteResponse invite, List<TimelineEntry> timeline,
                             Journey journey, UUID jobPositionId, JobLevel jobLevel, UUID groupId,
                             ExamResponse exam, RegistrationResponse registration) {
}
