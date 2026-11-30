package com.arktall.membership.record;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmployeeDependentRepository extends JpaRepository<EmployeeDependent, UUID> {

    List<EmployeeDependent> findByMembershipIdAndValidToIsNullOrderByBirthDateAsc(UUID membershipId);
}
