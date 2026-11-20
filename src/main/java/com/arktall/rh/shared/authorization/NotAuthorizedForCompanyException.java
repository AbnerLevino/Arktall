package com.arktall.rh.shared.authorization;

import java.util.UUID;

public class NotAuthorizedForCompanyException extends RuntimeException {

    public NotAuthorizedForCompanyException(UUID personId, UUID companyId) {
        super("Person " + personId + " is not authorized to act in company " + companyId);
    }
}
