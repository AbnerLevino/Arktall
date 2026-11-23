package com.arktall.rh.company.company;

/** Busca do Painel com menos caracteres que o mínimo (evita devolver metade das empresas de uma vez). */
public class CompanySearchTooShortException extends RuntimeException {

    public CompanySearchTooShortException(int minimumLength) {
        super("A busca precisa de pelo menos " + minimumLength + " caracteres");
    }
}
