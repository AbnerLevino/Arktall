package com.arktall.admission.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Também quando a pessoa não pode ver a admissão: não revela que ela existe. */
public class AdmissionNotFoundException extends ApiException {

    public AdmissionNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Admissão não encontrada.");
    }
}
