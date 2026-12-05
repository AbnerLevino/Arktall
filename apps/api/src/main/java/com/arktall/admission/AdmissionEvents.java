package com.arktall.admission;

/** Eventos da admissão na outbox (ADMISSAO-TECNICO §7.1). {@code PersonHired} sai do MembershipService. */
public final class AdmissionEvents {

    public static final String AGGREGATE = "admission";
    public static final String STARTED = "AdmissionStarted";
    public static final String ITEM_RETURNED = "AdmissionItemReturned";
    /** Lote de devoluções (DEC-RH-110): o e-mail pela conta da empresa será consumidor deste evento. */
    public static final String ITEMS_RETURNED = "AdmissionItemsReturned";
    public static final String CONCLUDED = "AdmissionConcluded";
    public static final String CANCELLED = "AdmissionCancelled";

    private AdmissionEvents() {
    }
}
