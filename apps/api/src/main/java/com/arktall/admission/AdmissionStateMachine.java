package com.arktall.admission;

import com.arktall.admission.exception.InvalidTransitionException;

import java.util.Map;
import java.util.Set;

import static com.arktall.admission.AdmissionStatus.AWAITING_ADMITTEE;
import static com.arktall.admission.AdmissionStatus.CANCELLED;
import static com.arktall.admission.AdmissionStatus.CONCLUDED;
import static com.arktall.admission.AdmissionStatus.IN_REVIEW;
import static com.arktall.admission.AdmissionStatus.RETURNED;
import static com.arktall.admission.AdmissionStatus.WITH_ACCOUNTANT;

/**
 * Máquina de estados da admissão e do item — classe pura, sem banco (ADMISSAO-TECNICO §4.2/§4.3, RA-11 revisada).
 * Toda mudança de estado passa por aqui; o serviço só aplica o resultado. Testada transição por transição.
 */
public final class AdmissionStateMachine {

    /** Tabela da §4.2: de cada estado, para onde pode ir. */
    static final Map<AdmissionStatus, Set<AdmissionStatus>> ALLOWED = Map.of(
            AWAITING_ADMITTEE, Set.of(IN_REVIEW, CANCELLED),
            IN_REVIEW, Set.of(RETURNED, WITH_ACCOUNTANT, CONCLUDED, CANCELLED),
            RETURNED, Set.of(IN_REVIEW, RETURNED, CANCELLED),
            WITH_ACCOUNTANT, Set.of(IN_REVIEW, WITH_ACCOUNTANT, CONCLUDED, CANCELLED),
            CONCLUDED, Set.of(),
            CANCELLED, Set.of());

    private AdmissionStateMachine() {
    }

    /** Estado seguinte para a ação, ou exceção se a ação não vale no estado atual. */
    public static AdmissionStatus next(AdmissionStatus current, AdmissionAction action) {
        AdmissionStatus target = switch (action) {
            case SUBMIT -> current == AWAITING_ADMITTEE || current == RETURNED ? IN_REVIEW : null;
            case RETURN_ITEM -> current == IN_REVIEW || current == RETURNED ? RETURNED : null;
            case EXPORT -> current == IN_REVIEW || current == WITH_ACCOUNTANT ? WITH_ACCOUNTANT : null;
            case REOPEN -> current == WITH_ACCOUNTANT ? IN_REVIEW : null;
            case CONCLUDE -> current == IN_REVIEW || current == WITH_ACCOUNTANT ? CONCLUDED : null;
            case CANCEL -> current.isTerminal() ? null : CANCELLED;
        };
        if (target == null || !ALLOWED.get(current).contains(target)) {
            throw new InvalidTransitionException(message(current, action));
        }
        return target;
    }

    /** O admitido só edita enquanto a admissão está com ele. */
    public static boolean admitteeCanEdit(AdmissionStatus status) {
        return status == AWAITING_ADMITTEE || status == RETURNED;
    }

    /**
     * O RH confere cada item quando ele chega (DEC-RH-91): aprova, marca para devolver e dispensa também enquanto a
     * pessoa ainda preenche, não só depois do envio final.
     */
    public static boolean canReview(AdmissionStatus status) {
        return status == AWAITING_ADMITTEE || status == IN_REVIEW || status == RETURNED;
    }

    /** Documentos da empresa podem ser gerados antes do envio ao contador. */
    public static boolean canGenerate(AdmissionStatus status) {
        return status == AWAITING_ADMITTEE || status == IN_REVIEW || status == RETURNED;
    }

    // ---- item ----

    /** O admitido envia (ou reenvia) o item: preencheu, enviou o arquivo ou deu o aceite. */
    public static ItemStatus submitItem(ItemStatus current) {
        if (current == ItemStatus.PENDING || current == ItemStatus.SUBMITTED || current == ItemStatus.RETURNED) {
            return ItemStatus.SUBMITTED;
        }
        throw new InvalidTransitionException(current == ItemStatus.APPROVED
                ? "Esse item já foi aprovado pelo RH."
                : "Esse item foi dispensado pelo RH.");
    }

    public static ItemStatus approveItem(ItemStatus current) {
        if (current == ItemStatus.SUBMITTED) {
            return ItemStatus.APPROVED;
        }
        throw new InvalidTransitionException("Só um item enviado pode ser aprovado.");
    }

    /** Devolver: um item enviado, ou um aprovado por ação explícita do RH (§4.3). Comentário é do serviço. */
    public static ItemStatus returnItem(ItemStatus current) {
        if (current == ItemStatus.SUBMITTED || current == ItemStatus.APPROVED) {
            return ItemStatus.RETURNED;
        }
        throw new InvalidTransitionException("Só um item enviado ou aprovado pode ser devolvido.");
    }

    public static ItemStatus waiveItem(ItemStatus current) {
        if (current == ItemStatus.PENDING || current == ItemStatus.SUBMITTED || current == ItemStatus.RETURNED) {
            return ItemStatus.WAIVED;
        }
        throw new InvalidTransitionException("Esse item já está resolvido.");
    }

    private static String message(AdmissionStatus current, AdmissionAction action) {
        return switch (action) {
            case SUBMIT -> "A admissão não está com o admitido para envio.";
            case RETURN_ITEM -> "Só dá para devolver itens durante a revisão.";
            case EXPORT -> "Só dá para exportar ao contador depois da revisão.";
            case REOPEN -> "Só uma admissão com o contador volta para revisão.";
            case CONCLUDE -> "Só dá para concluir uma admissão revisada.";
            case CANCEL -> "Essa admissão já foi " + (current == CONCLUDED ? "concluída." : "cancelada.");
        };
    }
}
