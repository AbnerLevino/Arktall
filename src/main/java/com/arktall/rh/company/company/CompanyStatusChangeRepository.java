package com.arktall.rh.company.company;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CompanyStatusChangeRepository extends JpaRepository<CompanyStatusChange, UUID> {

    List<CompanyStatusChange> findByCompanyIdOrderByChangedAtAsc(UUID companyId);
}
