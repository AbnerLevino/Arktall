package com.arktall.membership.invite.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

public class AlreadyInTeamException extends ApiException {

    public AlreadyInTeamException() {
        super(HttpStatus.CONFLICT, "Você já faz parte da equipe dessa empresa.");
    }
}
