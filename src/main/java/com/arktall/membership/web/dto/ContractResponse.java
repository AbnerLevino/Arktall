package com.arktall.membership.web.dto;

import com.arktall.membership.EndReason;
import com.arktall.membership.contract.EmploymentContract;
import com.arktall.membership.contract.EmploymentType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ContractResponse(UUID id, UUID membershipId, EmploymentType employmentType, String jobTitle,
                                BigDecimal salaryAmount, BigDecimal weeklyHours, BigDecimal contractValue,
                                LocalDate plannedEndDate, LocalDate validFrom, LocalDate validTo,
                                EndReason endReason) {
    public static ContractResponse of(EmploymentContract c) {
        return new ContractResponse(c.getId(), c.getMembershipId(), c.getEmploymentType(), c.getJobTitle(),
                c.getSalaryAmount(), c.getWeeklyHours(), c.getContractValue(), c.getPlannedEndDate(),
                c.getValidFrom(), c.getValidTo(), c.getEndReason());
    }
}
