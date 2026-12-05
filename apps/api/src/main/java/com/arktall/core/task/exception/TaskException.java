package com.arktall.core.task.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

public class TaskException extends ApiException {

    public TaskException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
