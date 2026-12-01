package com.arktall.admission.web.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ArrivingInTeam(UUID admissionId, String name, String jobTitle, LocalDate startDate,
                             UUID departmentId, boolean ready) {
}
