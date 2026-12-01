package com.arktall.membership.record.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidRecordException extends ApiException {

    public InvalidRecordException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
