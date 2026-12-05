package com.arktall.admission.web.dto;

import com.arktall.admission.MedicalExam;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ExamResultRequest(@NotNull MedicalExam.Result result, @Size(max = 1000) String notes) {
}
