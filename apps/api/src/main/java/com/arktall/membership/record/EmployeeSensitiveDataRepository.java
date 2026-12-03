package com.arktall.membership.record;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmployeeSensitiveDataRepository extends JpaRepository<EmployeeSensitiveData, UUID> {

    Optional<EmployeeSensitiveData> findByMembershipId(UUID membershipId);
}
