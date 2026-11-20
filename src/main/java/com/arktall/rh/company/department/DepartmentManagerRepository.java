package com.arktall.rh.company.department;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DepartmentManagerRepository extends JpaRepository<DepartmentManager, UUID> {

    List<DepartmentManager> findByMembershipIdAndUnassignedAtIsNull(UUID membershipId);

    Optional<DepartmentManager> findByDepartmentIdAndMembershipIdAndUnassignedAtIsNull(UUID departmentId,
                                                                                        UUID membershipId);
}
