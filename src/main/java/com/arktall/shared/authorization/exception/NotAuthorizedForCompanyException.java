package com.arktall.shared.authorization.exception;

import java.util.UUID;

public class NotAuthorizedForCompanyException extends RuntimeException {

    public NotAuthorizedForCompanyException(UUID personId, UUID companyId) {
        super("Person " + personId + " is not authorized to act in company " + companyId);
    }
}
