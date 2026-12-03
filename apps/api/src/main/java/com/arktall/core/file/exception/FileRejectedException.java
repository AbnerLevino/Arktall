package com.arktall.core.file.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

public class FileRejectedException extends ApiException {

    public FileRejectedException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
