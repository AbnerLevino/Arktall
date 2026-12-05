package com.arktall.company.position.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Cargo inexistente ou nome repetido (mensagem pronta para a tela). */
public class JobPositionException extends ApiException {

    public JobPositionException(HttpStatus status, String message) {
        super(status, message);
    }
}
