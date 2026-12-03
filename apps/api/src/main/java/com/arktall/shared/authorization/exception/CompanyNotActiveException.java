package com.arktall.shared.authorization.exception;

import java.util.UUID;

public class CompanyNotActiveException extends RuntimeException {

    public CompanyNotActiveException(UUID companyId) {
        super("Company is not active: " + companyId);
    }
}
