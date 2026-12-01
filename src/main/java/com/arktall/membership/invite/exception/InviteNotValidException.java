package com.arktall.membership.invite.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Mesma mensagem para token inexistente, expirado, usado ou revogado: não revela qual é o caso a quem chuta. */
public class InviteNotValidException extends ApiException {

    public InviteNotValidException() {
        super(HttpStatus.NOT_FOUND, "Este convite não é válido. Peça um link novo a quem convidou você.");
    }
}
