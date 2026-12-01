package com.arktall.admission.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Transição inválida da admissão ou do item (padrão do projeto: exceção específica + handler). */
public class InvalidTransitionException extends ApiException {

    public InvalidTransitionException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
