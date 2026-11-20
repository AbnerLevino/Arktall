package com.arktall.rh.company.company;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;

    public CompanyService(CompanyRepository companyRepository) {
        this.companyRepository = companyRepository;
    }

    public Company create(String legalName, String tradeName, String taxId) {
        if (!CnpjValidator.isValid(taxId)) {
            throw new InvalidTaxIdException(taxId);
        }
        if (companyRepository.existsByTaxId(taxId)) {
            throw new TaxIdAlreadyInUseException(taxId);
        }
        Company company = new Company(UUID.randomUUID(), legalName, tradeName, taxId, Instant.now());
        return companyRepository.save(company);
    }

    public Company changeStatus(UUID companyId, CompanyStatus newStatus) {
        Company company = findById(companyId);
        company.changeStatus(newStatus, Instant.now());
        return companyRepository.save(company);
    }

    public Company findById(UUID companyId) {
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new CompanyNotFoundException(companyId));
    }
}
