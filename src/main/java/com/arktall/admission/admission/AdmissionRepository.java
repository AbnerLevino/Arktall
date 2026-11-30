package com.arktall.admission.admission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdmissionRepository extends JpaRepository<Admission, UUID> {

    List<Admission> findByCompanyIdOrderByStartDateAsc(UUID companyId);

    List<Admission> findByCompanyIdAndDepartmentIdInOrderByStartDateAsc(UUID companyId,
                                                                       Collection<UUID> departmentIds);

    Optional<Admission> findFirstByMembershipIdOrderByCreatedAtDesc(UUID membershipId);
}
