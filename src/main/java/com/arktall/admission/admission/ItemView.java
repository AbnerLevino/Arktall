package com.arktall.admission.admission;

import com.arktall.admission.requirement.AdmissionRequirement;

import java.util.Comparator;

/** Item da admissão junto do que o catálogo diz sobre ele (seção, rótulo, tipo, "por que pedimos"). */
public record ItemView(AdmissionItem item, AdmissionRequirement requirement) {

    static final Comparator<ItemView> ORDER = Comparator
            .comparing((ItemView v) -> v.requirement().getSection())
            .thenComparingInt(v -> v.requirement().getSortOrder());
}
