package com.arktall.rh.membership.assignment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MembershipAssignmentRepository extends JpaRepository<MembershipAssignment, UUID> {

    Optional<MembershipAssignment> findByMembershipIdAndUnassignedAtIsNull(UUID membershipId);
}
