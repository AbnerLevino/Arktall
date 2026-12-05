package com.arktall.admission.web.dto;

import com.arktall.admission.MedicalExam;

import java.time.Instant;

public record ExamResponse(String clinic, Instant scheduledAt, MedicalExam.Result result, String notes,
                           Instant resultAt) {
}
