package com.arktall.membership.contract.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Termos ou término de contrato que violam uma regra do DEC-RH-53 (mensagem pronta para a tela). */
public class InvalidContractException extends ApiException {

    public InvalidContractException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
