package com.arktall.core.file.exception;

import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;

/** Também usada quando a pessoa não pode ver o arquivo: não revela que ele existe. */
public class FileNotFoundException extends ApiException {

    public FileNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Arquivo não encontrado.");
    }
}
