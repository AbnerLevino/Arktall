package com.arktall.admission.web.dto;

import com.arktall.admission.ContractCombos;
import com.arktall.membership.contract.EmploymentType;

import java.util.List;

public record ComboResponse(EmploymentType employmentType, boolean enabled, List<ContractCombos.ComboStep> steps,
                            List<ComboRequirementResponse> requirements, Integer trialFirstDays,
                            Integer trialSecondDays) {
}
