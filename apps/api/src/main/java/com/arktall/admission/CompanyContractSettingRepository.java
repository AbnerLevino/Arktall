package com.arktall.admission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CompanyContractSettingRepository
        extends JpaRepository<CompanyContractSetting, CompanyContractSetting.Key> {

    List<CompanyContractSetting> findByCompanyId(UUID companyId);
}
