package com.arktall.admission.web.dto;

import com.arktall.membership.contract.EmploymentType;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record GroupResponse(UUID id, String name, EmploymentType employmentType, LocalDate startDate,
                            List<SummaryResponse> admissions) {
}
