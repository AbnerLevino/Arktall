package com.arktall.admission.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Regra de negócio da admissão não atendida (mensagem pronta para a tela). */
public class AdmissionRuleException extends ApiException {

    public AdmissionRuleException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
