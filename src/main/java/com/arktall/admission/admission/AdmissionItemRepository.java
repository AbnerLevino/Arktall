package com.arktall.admission.admission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AdmissionItemRepository extends JpaRepository<AdmissionItem, UUID> {

    List<AdmissionItem> findByAdmissionId(UUID admissionId);

    List<AdmissionItem> findByAdmissionIdIn(Collection<UUID> admissionIds);
}
