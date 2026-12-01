package com.arktall.admission.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

public class FormValidationException extends ApiException {

    public FormValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
