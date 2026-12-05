package com.arktall.admission.web.dto;

import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ScheduleExamRequest(@Size(max = 150) String clinic, Instant scheduledAt) {
}
