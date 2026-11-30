package com.arktall.admission.admission;

/** Eventos da admissão na outbox (ADMISSAO-TECNICO §7.1). {@code PersonHired} sai do MembershipService. */
public final class AdmissionEvents {

    public static final String AGGREGATE = "admission";
    public static final String STARTED = "AdmissionStarted";
    public static final String ITEM_RETURNED = "AdmissionItemReturned";
    public static final String CONCLUDED = "AdmissionConcluded";
    public static final String CANCELLED = "AdmissionCancelled";

    private AdmissionEvents() {
    }
}
