package com.arktall.admission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ContractStepRuleRepository extends JpaRepository<ContractStepRule, UUID> {
}
