package com.arktall.membership.invite.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

public class InviteEmailMismatchException extends ApiException {

    public InviteEmailMismatchException() {
        super(HttpStatus.FORBIDDEN, "Este convite foi enviado para outro e-mail. Entre com a conta desse e-mail.");
    }
}
