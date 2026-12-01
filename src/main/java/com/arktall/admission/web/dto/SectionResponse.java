package com.arktall.admission.web.dto;

import com.arktall.admission.requirement.RequirementSection;

import java.util.List;

public record SectionResponse(RequirementSection section, List<ItemResponse> items) {
}
