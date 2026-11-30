package com.arktall.admission.requirement;

import com.arktall.membership.contract.EmploymentType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** Lê o catálogo de exigências por tipo de contrato, na ordem das seções e de {@code sort_order}. */
@Service
public class RequirementCatalog {

    private final AdmissionRequirementRepository repository;

    public RequirementCatalog(AdmissionRequirementRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<AdmissionRequirement> forEmploymentType(EmploymentType type) {
        return repository.findForEmploymentType(type.name()).stream()
                .sorted(Comparator.comparing(AdmissionRequirement::getSection)
                        .thenComparingInt(AdmissionRequirement::getSortOrder))
                .toList();
    }
}
