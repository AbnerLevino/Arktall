package com.arktall.admission.web.dto;

import java.util.List;
import java.util.UUID;

public record GroupStartedResponse(UUID id, String name, List<StartedResponse> admissions) {
}
