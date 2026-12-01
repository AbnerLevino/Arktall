package com.arktall.core.document.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Ação de retenção que não vale no estado do documento (guarda legal, prazo, já descartado). */
public class RetentionException extends ApiException {

    public RetentionException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
