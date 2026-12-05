package com.arktall.company.position;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobPositionRepository extends JpaRepository<JobPosition, UUID> {

    List<JobPosition> findByCompanyIdAndActiveTrueOrderByFamilyAscNameAsc(UUID companyId);

    Optional<JobPosition> findByIdAndCompanyId(UUID id, UUID companyId);

    boolean existsByCompanyIdAndActiveTrueAndNameIgnoreCase(UUID companyId, String name);
}
