package com.arktall.core.document;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Cálculo de retain_until por marco (ADMISSAO-TECNICO §8), sem banco. */
class RetentionCalculatorTest {

    static final LocalDate DOC = LocalDate.of(2026, 3, 10);
    static final LocalDate TERM = LocalDate.of(2027, 6, 30);

    @Test
    void permanentAndConsentNeverGetADate() {
        assertThat(RetentionCalculator.retainUntil(policy(RetentionTrigger.PERMANENT, null, null), DOC, TERM, TERM,
                TERM)).isNull();
        assertThat(RetentionCalculator.retainUntil(policy(RetentionTrigger.CONSENT, null, null), DOC, TERM, null,
                null)).isNull();
    }

    @Test
    void afterTerminationWaitsForTheTermination() {
        RetentionPolicy aso = policy(RetentionTrigger.AFTER_TERMINATION, 20, null);
        assertThat(RetentionCalculator.retainUntil(aso, DOC, null, null, null)).isNull();
        assertThat(RetentionCalculator.retainUntil(aso, DOC, TERM, null, null)).isEqualTo(TERM.plusYears(20));
    }

    @Test
    void fiveYearsWithMinimumOfTwoAfterTerminationTakesTheLater() {
        RetentionPolicy general = policy(RetentionTrigger.AFTER_DOCUMENT_DATE, 5, 2);
        // ativo: guarda enquanto ativo
        assertThat(RetentionCalculator.retainUntil(general, DOC, null, null, null)).isNull();
        // desligado cedo: 5 anos do documento é maior
        assertThat(RetentionCalculator.retainUntil(general, DOC, TERM, null, null)).isEqualTo(DOC.plusYears(5));
        // desligado tarde: 2 anos após a rescisão é maior
        LocalDate lateTermination = LocalDate.of(2034, 1, 15);
        assertThat(RetentionCalculator.retainUntil(general, DOC, lateTermination, null, null))
                .isEqualTo(lateTermination.plusYears(2));
    }

    @Test
    void benefitEndAndEndOfPurpose() {
        assertThat(RetentionCalculator.retainUntil(policy(RetentionTrigger.AFTER_BENEFIT_END, 5, null), DOC, null,
                TERM, null)).isEqualTo(TERM.plusYears(5));
        assertThat(RetentionCalculator.retainUntil(policy(RetentionTrigger.END_OF_PURPOSE, 0, null), DOC, null, null,
                TERM)).isEqualTo(TERM);
        assertThat(RetentionCalculator.retainUntil(policy(RetentionTrigger.END_OF_PURPOSE, 0, null), DOC, null, null,
                null)).isNull();
    }

    private static RetentionPolicy policy(RetentionTrigger trigger, Integer years, Integer minAfterTermination) {
        return new RetentionPolicy(UUID.randomUUID(), "T", "X", trigger, years, minAfterTermination, "teste",
                LocalDate.of(2000, 1, 1), "PROPOSTA");
    }
}
