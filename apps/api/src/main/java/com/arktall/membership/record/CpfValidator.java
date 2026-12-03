package com.arktall.membership.record;

/** CPF: 11 dígitos com os dois verificadores (módulo 11); sequências repetidas são inválidas. */
public final class CpfValidator {

    private CpfValidator() {
    }

    /** Só os dígitos, ou {@code null} se vazio. */
    public static String normalize(String cpf) {
        if (cpf == null) {
            return null;
        }
        String digits = cpf.replaceAll("\\D", "");
        return digits.isEmpty() ? null : digits;
    }

    public static boolean isValid(String cpf) {
        String d = normalize(cpf);
        if (d == null || d.length() != 11 || d.chars().distinct().count() == 1) {
            return false;
        }
        return digit(d, 9) == d.charAt(9) - '0' && digit(d, 10) == d.charAt(10) - '0';
    }

    private static int digit(String d, int length) {
        int sum = 0;
        for (int i = 0; i < length; i++) {
            sum += (d.charAt(i) - '0') * (length + 1 - i);
        }
        int rest = (sum * 10) % 11;
        return rest == 10 ? 0 : rest;
    }

    /** Para telas: {@code ***.456.789-**}. */
    public static String mask(String cpf) {
        String d = normalize(cpf);
        if (d == null || d.length() != 11) {
            return null;
        }
        return "***." + d.substring(3, 6) + "." + d.substring(6, 9) + "-**";
    }
}
