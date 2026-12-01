package com.arktall.membership.web.dto;

import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.contract.EmploymentType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContractTermsRequest(@NotNull EmploymentType employmentType, @Size(max = 150) String jobTitle,
                                    @PositiveOrZero BigDecimal salaryAmount, @Positive BigDecimal weeklyHours,
                                    @PositiveOrZero BigDecimal contractValue, LocalDate plannedEndDate) {
    public ContractTerms toTerms() {
        return new ContractTerms(employmentType, jobTitle, salaryAmount, weeklyHours, contractValue,
                plannedEndDate);
    }
}
