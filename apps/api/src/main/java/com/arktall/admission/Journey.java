package com.arktall.admission;

import java.time.LocalDate;
import java.util.List;

/**
 * O caminho da admissão de uma pessoa (DEC-RH-99, DEC-RH-107): as etapas que se aplicam ao tipo de contrato, o estado
 * de cada uma, com quem está, prazo, trava e o próximo passo. Calculado por {@link JourneyCalculator}; as telas só
 * desenham, nunca calculam lei.
 *
 * @param current primeira etapa não concluída; {@code null} quando a admissão terminou ou foi cancelada
 * @param next    o próximo passo; prioriza o que o RH pode fazer agora; {@code null} quando não há nada a fazer
 */
public record Journey(List<Step> steps, StepCode current, NextAction next) {

    /** Etapas canônicas, na ordem. Fixas no código porque cada uma tem comportamento próprio (DEC-RH-99). */
    public enum StepCode { PROPOSAL, COLLECTION, MEDICAL_EXAM, SIGNATURES, REGISTRATION, FIRST_DAY }

    /** {@code BLOCKED} = trava legal (ex.: assinar sem ASO apto); {@code NOT_STARTED} = espera etapas anteriores. */
    public enum StepState { NOT_STARTED, IN_PROGRESS, BLOCKED, DONE }

    /** Com quem está a etapa ("com quem", DEC-RH-97). */
    public enum Party { HR, ADMITTEE, ACCOUNTANT, MANAGER }

    public enum ActionKind {
        /** A pessoa ainda não aceitou o convite. */
        WAIT_ACCEPTANCE,
        /** Há itens enviados esperando a conferência do RH. */
        REVIEW,
        /** Há documentos do RH para gerar. */
        GENERATE,
        /** A pessoa tem itens a enviar ou corrigir. */
        WAIT_ADMITTEE,
        /** Tudo pronto: o RH manda ao responsável pelo registro (DEC-RH-93). */
        SEND_TO_REGISTRATION,
        /** O responsável pelo registro está com a admissão. */
        WAIT_REGISTRATION,
        /** Tudo pronto e sem registro (PJ, temporário): o RH conclui. */
        CONCLUDE,
        /** Admissão concluída, antes do primeiro dia. */
        PREPARE_FIRST_DAY
    }

    /**
     * @param waitingOn com quem está; {@code null} quando concluída ou parada esperando etapa anterior
     * @param dueDate   prazo calculado (nunca digitado, DEC-RH-107); {@code null} quando a etapa não tem prazo
     * @param blockedBy etapa que trava esta (só com {@code BLOCKED})
     * @param resolved  itens obrigatórios resolvidos (aprovados ou dispensados) da etapa
     * @param total     itens obrigatórios da etapa
     * @param legalBasis base legal mostrável (ex.: "S-2200"); {@code null} quando não há
     */
    public record Step(StepCode code, StepState state, Party waitingOn, LocalDate dueDate, StepCode blockedBy,
                       int resolved, int total, String legalBasis) {
    }

    /** @param count quantos itens a ação envolve (ex.: 2 documentos para conferir); 0 quando não se aplica */
    public record NextAction(StepCode step, ActionKind kind, Party party, int count) {
    }
}
