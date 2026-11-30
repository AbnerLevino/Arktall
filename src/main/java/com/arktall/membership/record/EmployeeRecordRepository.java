package com.arktall.membership.record;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmployeeRecordRepository extends JpaRepository<EmployeeRecord, UUID> {

    Optional<EmployeeRecord> findByMembershipId(UUID membershipId);
}
