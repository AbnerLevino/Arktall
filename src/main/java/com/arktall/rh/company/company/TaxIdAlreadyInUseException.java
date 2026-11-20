package com.arktall.rh.company.company;

public class TaxIdAlreadyInUseException extends RuntimeException {

    public TaxIdAlreadyInUseException(String taxId) {
        super("CNPJ already in use: " + taxId);
    }
}
