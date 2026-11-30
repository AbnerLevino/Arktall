package com.arktall.admission.admission;

/** Estados da admissão (ADMISSAO-TECNICO §4.2). */
public enum AdmissionStatus {
    AWAITING_ADMITTEE,
    IN_REVIEW,
    RETURNED,
    WITH_ACCOUNTANT,
    CONCLUDED,
    CANCELLED;

    public boolean isTerminal() {
        return this == CONCLUDED || this == CANCELLED;
    }
}
