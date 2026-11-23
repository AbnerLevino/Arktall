package com.arktall.rh.membership.membership;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    Optional<Membership> findByPersonIdAndCompanyIdAndEndDateIsNull(UUID personId, UUID companyId);

    List<Membership> findByCompanyId(UUID companyId);

    List<Membership> findByCompanyIdAndEndDateIsNull(UUID companyId);
}
