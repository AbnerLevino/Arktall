package com.arktall.rh.company.company;

import java.util.UUID;

public class CompanyStatusUnchangedException extends RuntimeException {

    public CompanyStatusUnchangedException(UUID companyId, CompanyStatus status) {
        super("Company " + companyId + " is already " + status);
    }
}
