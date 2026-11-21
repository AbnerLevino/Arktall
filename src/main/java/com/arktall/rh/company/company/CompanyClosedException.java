package com.arktall.rh.company.company;

import java.util.UUID;

public class CompanyClosedException extends RuntimeException {

    public CompanyClosedException(UUID companyId) {
        super("Company is closed and its status can no longer change: " + companyId);
    }
}
