package com.arktall.membership.contract.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

import java.util.UUID;

public class ContractNotFoundException extends ApiException {

    public ContractNotFoundException(UUID membershipId) {
        super(HttpStatus.CONFLICT, "Essa pessoa não tem contrato em vigor.");
    }
}
