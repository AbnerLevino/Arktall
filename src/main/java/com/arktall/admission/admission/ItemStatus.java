package com.arktall.admission.admission;

/** Estados do item (ADMISSAO-TECNICO §4.3). */
public enum ItemStatus {
    PENDING,
    SUBMITTED,
    APPROVED,
    RETURNED,
    WAIVED;

    /** Resolvido para a conclusão: aprovado ou dispensado. */
    public boolean isResolved() {
        return this == APPROVED || this == WAIVED;
    }
}
