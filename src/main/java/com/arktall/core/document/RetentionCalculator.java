package com.arktall.core.document;

import java.time.LocalDate;

/**
 * Cálculo puro de {@code retain_until} (ADMISSAO-TECNICO §8). Sem banco: recebe a política e os marcos conhecidos.
 * Vazio ({@code null}) = ainda não calculável (o marco não aconteceu: "guardar enquanto ativo") ou permanente.
 */
public final class RetentionCalculator {

    private RetentionCalculator() {
    }

    /**
     * @param documentDate    data do documento
     * @param terminationDate data do desligamento, se já aconteceu
     * @param benefitEndDate  fim do benefício (dependentes), se já aconteceu
     * @param purposeEndDate  fim da finalidade (candidato não contratado), se já aconteceu
     */
    public static LocalDate retainUntil(RetentionPolicy policy, LocalDate documentDate, LocalDate terminationDate,
                                        LocalDate benefitEndDate, LocalDate purposeEndDate) {
        int years = policy.getDurationYears() == null ? 0 : policy.getDurationYears();
        return switch (policy.getTrigger()) {
            case PERMANENT, CONSENT -> null;
            case AFTER_TERMINATION -> terminationDate == null ? null : terminationDate.plusYears(years);
            case AFTER_DOCUMENT_DATE -> {
                LocalDate byDocument = documentDate.plusYears(years);
                Integer min = policy.getMinYearsAfterTermination();
                if (min == null) {
                    yield byDocument;
                }
                // "5 anos, mínimo de 2 após a rescisão": enquanto ativo, guarda; no desligamento, o maior dos dois.
                if (terminationDate == null) {
                    yield null;
                }
                LocalDate byTermination = terminationDate.plusYears(min);
                yield byDocument.isAfter(byTermination) ? byDocument : byTermination;
            }
            case AFTER_BENEFIT_END -> benefitEndDate == null ? null : benefitEndDate.plusYears(years);
            case END_OF_PURPOSE -> purposeEndDate == null ? null : purposeEndDate.plusYears(years);
        };
    }
}
