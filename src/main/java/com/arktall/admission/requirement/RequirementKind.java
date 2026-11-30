package com.arktall.admission.requirement;

public enum RequirementKind {
    /** O admitido preenche uma parte da ficha ({@link FormCode}). */
    FORM_SECTION,
    /** O admitido envia um arquivo. */
    FILE,
    /** O admitido dá ciência (aceite eletrônico simples), de um texto ou de um documento gerado. */
    ACKNOWLEDGEMENT,
    /** O RH gera o documento a partir de um modelo. */
    GENERATED_DOCUMENT;

    /** Quem age no item: o admitido, ou o RH (documento gerado). */
    public boolean filledByAdmittee() {
        return this != GENERATED_DOCUMENT;
    }
}
