package com.arktall.rh.company.company;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CnpjValidatorTest {

    @Test
    void acceptsValidCnpjWithPunctuation() {
        assertThat(CnpjValidator.isValid("11.222.333/0001-81")).isTrue();
    }

    @Test
    void acceptsValidCnpjWithOnlyDigits() {
        assertThat(CnpjValidator.isValid("11222333000181")).isTrue();
    }

    @Test
    void rejectsWrongCheckDigit() {
        assertThat(CnpjValidator.isValid("11.222.333/0001-82")).isFalse();
    }

    @Test
    void rejectsAllDigitsEqual() {
        assertThat(CnpjValidator.isValid("00.000.000/0000-00")).isFalse();
    }

    @Test
    void rejectsWrongLength() {
        assertThat(CnpjValidator.isValid("11.222.333/0001-8")).isFalse();
    }

    @Test
    void rejectsNull() {
        assertThat(CnpjValidator.isValid(null)).isFalse();
    }
}
