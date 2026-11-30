package com.arktall.admission.admission;

import java.util.List;

/**
 * Progresso para a lista ("4 de 7"): itens obrigatórios resolvidos (aprovados ou dispensados) sobre o total de
 * obrigatórios; {@code awaitingReview} = enviados esperando o RH; {@code pending} = obrigatórios ainda não
 * resolvidos.
 */
public record Progress(int resolved, int total, int awaitingReview, int returned, int pending) {

    public static Progress of(List<AdmissionItem> items) {
        List<AdmissionItem> required = items.stream().filter(AdmissionItem::isRequired).toList();
        int resolved = (int) required.stream().filter(i -> i.getStatus().isResolved()).count();
        int awaiting = (int) items.stream().filter(i -> i.getStatus() == ItemStatus.SUBMITTED).count();
        int returned = (int) items.stream().filter(i -> i.getStatus() == ItemStatus.RETURNED).count();
        return new Progress(resolved, required.size(), awaiting, returned, required.size() - resolved);
    }

    public boolean allRequiredResolved() {
        return resolved == total;
    }
}
