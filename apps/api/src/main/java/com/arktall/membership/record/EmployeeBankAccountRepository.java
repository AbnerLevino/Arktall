package com.arktall.membership.record;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmployeeBankAccountRepository extends JpaRepository<EmployeeBankAccount, UUID> {

    Optional<EmployeeBankAccount> findByMembershipIdAndValidToIsNull(UUID membershipId);
}
