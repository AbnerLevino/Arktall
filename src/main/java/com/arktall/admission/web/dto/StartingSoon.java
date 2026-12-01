package com.arktall.admission.web.dto;

import com.arktall.admission.AdmissionStatus;

import java.time.LocalDate;
import java.util.UUID;

public record StartingSoon(UUID admissionId, String name, LocalDate startDate, int pendingItems,
                           AdmissionStatus status) {
}
