package com.arktall.admission.admission;

/** O que pode acontecer com uma admissão; cada ação leva a um estado conforme a {@link AdmissionStateMachine}. */
public enum AdmissionAction {
    /** O admitido envia (ou reenvia) para revisão. */
    SUBMIT,
    /** O RH devolve um item. */
    RETURN_ITEM,
    /** O RH exporta o pacote ao contador. */
    EXPORT,
    /** O contador apontou problema: volta à revisão. */
    REOPEN,
    CONCLUDE,
    CANCEL
}
