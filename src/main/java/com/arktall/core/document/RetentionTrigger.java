package com.arktall.core.document;

/** Marco a partir do qual o prazo de retenção conta (ADMISSAO-TECNICO §8). */
public enum RetentionTrigger {
    PERMANENT,
    AFTER_TERMINATION,
    AFTER_DOCUMENT_DATE,
    AFTER_BENEFIT_END,
    END_OF_PURPOSE,
    CONSENT
}
