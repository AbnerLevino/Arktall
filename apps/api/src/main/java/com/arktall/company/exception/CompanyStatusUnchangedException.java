package com.arktall.company.exception;

import com.arktall.company.CompanyStatus;

import java.util.UUID;

public class CompanyStatusUnchangedException extends RuntimeException {

    public CompanyStatusUnchangedException(UUID companyId, CompanyStatus status) {
        super("Company " + companyId + " is already " + status);
    }
}
