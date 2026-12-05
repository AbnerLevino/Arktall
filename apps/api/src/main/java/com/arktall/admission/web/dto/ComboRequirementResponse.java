package com.arktall.admission.web.dto;

import com.arktall.admission.Journey;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.admission.requirement.RequirementSection;

public record ComboRequirementResponse(String code, String label, RequirementSection section, RequirementKind kind,
                                       boolean required, Journey.StepCode step) {
}
