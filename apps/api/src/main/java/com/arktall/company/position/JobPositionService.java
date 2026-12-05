package com.arktall.company.position;

import com.arktall.company.position.exception.JobPositionException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Cargos da empresa (DEC-RH-100). */
@Service
public class JobPositionService {

    private final JobPositionRepository repository;

    public JobPositionService(JobPositionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<JobPosition> list(UUID companyId) {
        return repository.findByCompanyIdAndActiveTrueOrderByFamilyAscNameAsc(companyId);
    }

    @Transactional(readOnly = true)
    public JobPosition findActive(UUID companyId, UUID positionId) {
        return repository.findByIdAndCompanyId(positionId, companyId).filter(JobPosition::isActive)
                .orElseThrow(() -> new JobPositionException(HttpStatus.NOT_FOUND, "Cargo não encontrado."));
    }

    @Transactional
    public JobPosition create(UUID companyId, String name, String family, UUID createdBy) {
        String cleanName = name == null ? "" : name.strip();
        if (cleanName.isEmpty()) {
            throw new JobPositionException(HttpStatus.UNPROCESSABLE_ENTITY, "Informe o nome do cargo.");
        }
        if (repository.existsByCompanyIdAndActiveTrueAndNameIgnoreCase(companyId, cleanName)) {
            throw new JobPositionException(HttpStatus.CONFLICT, "Já existe um cargo com esse nome.");
        }
        String cleanFamily = family == null || family.isBlank() ? null : family.strip();
        return repository.save(new JobPosition(UUID.randomUUID(), companyId, cleanName, cleanFamily, createdBy,
                Instant.now()));
    }
}
