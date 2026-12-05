package com.arktall.admission.web.dto;

import com.arktall.admission.AdmissionService;
import com.arktall.company.position.JobLevel;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.contract.EmploymentType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record StartRequest(@NotBlank @Size(max = 150) String inviteeName,
                           @NotBlank @Email @Size(max = 254) String inviteeEmail,
                           MembershipRole role,
                           @NotNull EmploymentType employmentType,
                           @Size(max = 150) String jobTitle,
                           @PositiveOrZero BigDecimal salaryAmount,
                           @Positive BigDecimal weeklyHours,
                           @PositiveOrZero BigDecimal contractValue,
                           @NotNull LocalDate startDate,
                           LocalDate endDate,
                           UUID departmentId,
                           UUID managerMembershipId,
                           @Size(max = 1000) String firstDayNotes,
                           UUID jobPositionId,
                           JobLevel jobLevel) {
    public AdmissionService.StartAdmission toCommand() {
        return new AdmissionService.StartAdmission(inviteeName, inviteeEmail, role,
                new ContractTerms(employmentType, jobTitle, salaryAmount, weeklyHours, contractValue, endDate),
                departmentId, managerMembershipId, startDate, firstDayNotes, jobPositionId, jobLevel);
    }
}
