package com.arktall.rh.company;

public class InvalidTaxIdException extends RuntimeException {

    public InvalidTaxIdException(String taxId) {
        super("Invalid CNPJ: " + taxId);
    }
}
