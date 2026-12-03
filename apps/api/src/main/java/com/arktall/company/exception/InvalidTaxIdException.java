package com.arktall.company.exception;

public class InvalidTaxIdException extends RuntimeException {

    public InvalidTaxIdException(String taxId) {
        super("Invalid CNPJ: " + taxId);
    }
}
