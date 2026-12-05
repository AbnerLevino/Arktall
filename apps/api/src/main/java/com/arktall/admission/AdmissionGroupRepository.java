package com.arktall.admission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AdmissionGroupRepository extends JpaRepository<AdmissionGroup, UUID> {

    Optional<AdmissionGroup> findByIdAndCompanyId(UUID id, UUID companyId);
}
