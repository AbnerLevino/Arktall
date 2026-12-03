package com.arktall.core.document.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

public class DocumentNotFoundException extends ApiException {

    public DocumentNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Documento não encontrado.");
    }
}
