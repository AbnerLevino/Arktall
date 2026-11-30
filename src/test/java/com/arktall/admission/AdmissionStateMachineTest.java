package com.arktall.admission;

import com.arktall.admission.admission.AdmissionAction;
import com.arktall.admission.admission.AdmissionStateMachine;
import com.arktall.admission.admission.AdmissionStatus;
import com.arktall.admission.admission.InvalidTransitionException;
import com.arktall.admission.admission.ItemStatus;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.arktall.admission.admission.AdmissionAction.CANCEL;
import static com.arktall.admission.admission.AdmissionAction.CONCLUDE;
import static com.arktall.admission.admission.AdmissionAction.EXPORT;
import static com.arktall.admission.admission.AdmissionAction.REOPEN;
import static com.arktall.admission.admission.AdmissionAction.RETURN_ITEM;
import static com.arktall.admission.admission.AdmissionAction.SUBMIT;
import static com.arktall.admission.admission.AdmissionStatus.AWAITING_ADMITTEE;
import static com.arktall.admission.admission.AdmissionStatus.CANCELLED;
import static com.arktall.admission.admission.AdmissionStatus.CONCLUDED;
import static com.arktall.admission.admission.AdmissionStatus.IN_REVIEW;
import static com.arktall.admission.admission.AdmissionStatus.RETURNED;
import static com.arktall.admission.admission.AdmissionStatus.WITH_ACCOUNTANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Todas as transições da admissão (§4.2) e do item (§4.3), válidas e inválidas, sem banco. */
class AdmissionStateMachineTest {

    /** Tabela esperada: (estado, ação) → estado seguinte. Tudo o que não está aqui tem de ser recusado. */
    static final Map<AdmissionStatus, Map<AdmissionAction, AdmissionStatus>> EXPECTED = Map.of(
            AWAITING_ADMITTEE, Map.of(SUBMIT, IN_REVIEW, CANCEL, CANCELLED),
            IN_REVIEW, Map.of(RETURN_ITEM, RETURNED, EXPORT, WITH_ACCOUNTANT, CONCLUDE, CONCLUDED, CANCEL, CANCELLED),
            RETURNED, Map.of(SUBMIT, IN_REVIEW, RETURN_ITEM, RETURNED, CANCEL, CANCELLED),
            WITH_ACCOUNTANT, Map.of(REOPEN, IN_REVIEW, EXPORT, WITH_ACCOUNTANT, CONCLUDE, CONCLUDED,
                    CANCEL, CANCELLED),
            CONCLUDED, Map.of(),
            CANCELLED, Map.of());

    @Test
    void everyAdmissionTransitionFollowsTheTable() {
        for (AdmissionStatus from : AdmissionStatus.values()) {
            for (AdmissionAction action : AdmissionAction.values()) {
                AdmissionStatus expected = EXPECTED.get(from).get(action);
                if (expected == null) {
                    assertThatThrownBy(() -> AdmissionStateMachine.next(from, action))
                            .as("%s + %s deveria ser recusado", from, action)
                            .isInstanceOf(InvalidTransitionException.class);
                } else {
                    assertThat(AdmissionStateMachine.next(from, action)).as("%s + %s", from, action)
                            .isEqualTo(expected);
                }
            }
        }
    }

    @Test
    void whoCanActInEachState() {
        assertThat(AdmissionStateMachine.admitteeCanEdit(AWAITING_ADMITTEE)).isTrue();
        assertThat(AdmissionStateMachine.admitteeCanEdit(RETURNED)).isTrue();
        assertThat(AdmissionStateMachine.admitteeCanEdit(IN_REVIEW)).isFalse();
        assertThat(AdmissionStateMachine.canReview(IN_REVIEW)).isTrue();
        assertThat(AdmissionStateMachine.canReview(RETURNED)).isTrue();
        assertThat(AdmissionStateMachine.canReview(WITH_ACCOUNTANT)).isFalse();
        assertThat(AdmissionStateMachine.canGenerate(WITH_ACCOUNTANT)).isFalse();
        assertThat(AdmissionStateMachine.canGenerate(AWAITING_ADMITTEE)).isTrue();
    }

    @Test
    void itemTransitions() {
        assertThat(AdmissionStateMachine.submitItem(ItemStatus.PENDING)).isEqualTo(ItemStatus.SUBMITTED);
        assertThat(AdmissionStateMachine.submitItem(ItemStatus.RETURNED)).isEqualTo(ItemStatus.SUBMITTED);
        assertThat(AdmissionStateMachine.submitItem(ItemStatus.SUBMITTED)).isEqualTo(ItemStatus.SUBMITTED);
        assertThatThrownBy(() -> AdmissionStateMachine.submitItem(ItemStatus.APPROVED))
                .isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(() -> AdmissionStateMachine.submitItem(ItemStatus.WAIVED))
                .isInstanceOf(InvalidTransitionException.class);

        assertThat(AdmissionStateMachine.approveItem(ItemStatus.SUBMITTED)).isEqualTo(ItemStatus.APPROVED);
        for (ItemStatus s : new ItemStatus[]{ItemStatus.PENDING, ItemStatus.APPROVED, ItemStatus.RETURNED,
                ItemStatus.WAIVED}) {
            assertThatThrownBy(() -> AdmissionStateMachine.approveItem(s))
                    .isInstanceOf(InvalidTransitionException.class);
        }

        // aprovado volta a devolvido só por ação explícita do RH (§4.3)
        assertThat(AdmissionStateMachine.returnItem(ItemStatus.SUBMITTED)).isEqualTo(ItemStatus.RETURNED);
        assertThat(AdmissionStateMachine.returnItem(ItemStatus.APPROVED)).isEqualTo(ItemStatus.RETURNED);
        assertThatThrownBy(() -> AdmissionStateMachine.returnItem(ItemStatus.PENDING))
                .isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(() -> AdmissionStateMachine.returnItem(ItemStatus.WAIVED))
                .isInstanceOf(InvalidTransitionException.class);

        assertThat(AdmissionStateMachine.waiveItem(ItemStatus.PENDING)).isEqualTo(ItemStatus.WAIVED);
        assertThat(AdmissionStateMachine.waiveItem(ItemStatus.RETURNED)).isEqualTo(ItemStatus.WAIVED);
        assertThatThrownBy(() -> AdmissionStateMachine.waiveItem(ItemStatus.APPROVED))
                .isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(() -> AdmissionStateMachine.waiveItem(ItemStatus.WAIVED))
                .isInstanceOf(InvalidTransitionException.class);
    }
}
