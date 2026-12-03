package com.arktall.membership.contract;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmploymentContractRepository extends JpaRepository<EmploymentContract, UUID> {

    Optional<EmploymentContract> findByMembershipIdAndValidToIsNull(UUID membershipId);

    List<EmploymentContract> findByMembershipIdOrderByValidFromAsc(UUID membershipId);

    List<EmploymentContract> findByCompanyIdAndValidToIsNull(UUID companyId);
}
