package com.arktall.identity.authentication.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** O provedor não confirmou o e-mail: não dá para ligar a conta a uma pessoa por ele (DEC-RH-81). */
public class ExternalEmailNotVerifiedException extends ApiException {

    public ExternalEmailNotVerifiedException() {
        super(HttpStatus.UNAUTHORIZED, "O provedor não confirmou o seu e-mail. Entre com e-mail e senha.");
    }
}
