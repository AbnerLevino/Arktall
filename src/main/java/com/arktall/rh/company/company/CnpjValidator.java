package com.arktall.rh.company.company;

public final class CnpjValidator {

    private static final int[] FIRST_CHECK_DIGIT_WEIGHTS = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] SECOND_CHECK_DIGIT_WEIGHTS = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private CnpjValidator() {
    }

    public static boolean isValid(String taxId) {
        if (taxId == null) {
            return false;
        }
        String digits = taxId.replaceAll("\\D", "");
        // todos os dígitos iguais (ex.: "00000000000000") passam o cálculo do dígito verificador,
        // mas não são um CNPJ real.
        if (digits.length() != 14 || digits.chars().distinct().count() == 1) {
            return false;
        }
        int firstCheckDigit = checkDigit(digits.substring(0, 12), FIRST_CHECK_DIGIT_WEIGHTS);
        int secondCheckDigit = checkDigit(digits.substring(0, 12) + firstCheckDigit, SECOND_CHECK_DIGIT_WEIGHTS);
        String expected = digits.substring(0, 12) + firstCheckDigit + secondCheckDigit;
        return digits.equals(expected);
    }

    private static int checkDigit(String base, int[] weights) {
        int sum = 0;
        for (int i = 0; i < base.length(); i++) {
            sum += (base.charAt(i) - '0') * weights[i];
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }
}
