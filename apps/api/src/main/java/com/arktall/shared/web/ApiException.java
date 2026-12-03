package com.arktall.shared.web;

import org.springframework.http.HttpStatus;

/**
 * Exceção de domínio que já sabe o status HTTP e a mensagem para a tela. As exceções novas estendem esta classe e
 * são tratadas por um único handler no {@link ApiExceptionHandler}, em vez de um método por exceção. A mensagem
 * é sempre em português e nunca carrega dado pessoal (vai para a resposta, não para o log).
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
