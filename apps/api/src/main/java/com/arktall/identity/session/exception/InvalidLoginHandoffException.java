package com.arktall.identity.session.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Código de login já usado, vencido ou inexistente (DEC-RH-81). */
public class InvalidLoginHandoffException extends ApiException {

    public InvalidLoginHandoffException() {
        super(HttpStatus.UNAUTHORIZED, "O login expirou. Entre de novo.");
    }
}
