package com.arktall.admission;

import com.arktall.admission.Journey.ActionKind;
import com.arktall.admission.Journey.NextAction;
import com.arktall.admission.Journey.Party;
import com.arktall.admission.Journey.Step;
import com.arktall.admission.Journey.StepCode;
import com.arktall.admission.Journey.StepState;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.admission.requirement.RequirementSection;
import com.arktall.membership.contract.EmploymentType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Calcula o {@link Journey} de uma admissão a partir do estado que já existe (DEC-RH-99). Função pura, sem banco: o
 * mock das telas ({@code apps/ui/src/features/admission/journey/calculate.ts}) espelha esta classe e as duas são
 * testadas com os mesmos casos. Mudou aqui, muda lá.
 *
 * <p>O que se aplica a cada tipo de contrato vem de dois lugares:
 * <ul>
 *   <li><b>Exame, assinaturas e itens</b>: do catálogo de exigências ({@code admission_requirement}), que já é dado
 *       por tipo de contrato. A etapa existe quando a admissão tem itens dela;</li>
 *   <li><b>Proposta e registro</b>: de {@link #registrationEvent} e {@link #hasProposal}, regra da lei no código por
 *       enquanto. Vira dado (seed versionado) na fatia 5, quando registro e exame ganham comportamento próprio.</li>
 * </ul>
 */
public final class JourneyCalculator {

    private JourneyCalculator() {
    }

    /** O que o cálculo precisa saber de cada item. */
    public record ItemFact(RequirementSection section, RequirementKind kind, boolean required, ItemStatus status) {
    }

    /** Fotografia da admissão para o cálculo; {@code today} entra de fora para o teste controlar o tempo. */
    public record Input(AdmissionStatus status, EmploymentType employmentType, LocalDate startDate,
                        boolean inviteAccepted, List<ItemFact> items, LocalDate today) {
    }

    /** Evento do eSocial que registra a pessoa; {@code null} quando o tipo não tem registro (PJ, temporário). */
    public static String registrationEvent(EmploymentType type) {
        if (type.isEmployment()) {
            return "S-2200";
        }
        return type == EmploymentType.INTERN ? "S-2300" : null;
    }

    /** Temporário vem da agência: não há proposta da empresa, só cadastro (DEC-RH-99). */
    public static boolean hasProposal(EmploymentType type) {
        return type != EmploymentType.TEMPORARY;
    }

    /**
     * Prazo do registro. S-2200: até o dia anterior ao início. S-2300: a validar com contador (P-6), sem prazo por
     * enquanto.
     */
    static LocalDate registrationDue(String event, LocalDate startDate) {
        return "S-2200".equals(event) ? startDate.minusDays(1) : null;
    }

    static StepCode stepOf(RequirementSection section) {
        return switch (section) {
            case PERSONAL, DOCUMENTS, BENEFITS, DEPENDENTS, BANK -> StepCode.COLLECTION;
            case HEALTH -> StepCode.MEDICAL_EXAM;
            case CONTRACT -> StepCode.SIGNATURES;
            case FIRST_DAY -> StepCode.FIRST_DAY;
        };
    }

    public static Journey calculate(Input in) {
        Map<StepCode, List<ItemFact>> byStep = new EnumMap<>(StepCode.class);
        for (ItemFact item : in.items()) {
            byStep.computeIfAbsent(stepOf(item.section()), s -> new ArrayList<>()).add(item);
        }
        boolean concluded = in.status() == AdmissionStatus.CONCLUDED;
        boolean cancelled = in.status() == AdmissionStatus.CANCELLED;
        // Hoje o RH só confere depois que a pessoa envia tudo (ADMISSAO-TECNICO §4.2). Na fatia 4 passa a conferir
        // cada item quando chega (DEC-RH-91) e esta trava sai.
        boolean reviewable = in.status() == AdmissionStatus.IN_REVIEW || in.status() == AdmissionStatus.RETURNED;

        List<Step> steps = new ArrayList<>();
        boolean proposalDone = in.inviteAccepted() || concluded;
        if (hasProposal(in.employmentType())) {
            steps.add(proposalDone ? done(StepCode.PROPOSAL, 0, 0, null, null)
                    : new Step(StepCode.PROPOSAL, StepState.IN_PROGRESS, Party.ADMITTEE, null, null, 0, 0, null));
        }

        List<ItemFact> collection = byStep.getOrDefault(StepCode.COLLECTION, List.of());
        Step collectionStep = proposalDone
                ? itemStep(StepCode.COLLECTION, collection, concluded, reviewable)
                : notStarted(StepCode.COLLECTION, collection);
        steps.add(collectionStep);

        // Exame em paralelo com a coleta: abre junto com ela, logo depois do aceite (DEC-RH-99).
        List<ItemFact> exam = byStep.get(StepCode.MEDICAL_EXAM);
        Step examStep = null;
        if (exam != null) {
            examStep = proposalDone ? itemStep(StepCode.MEDICAL_EXAM, exam, concluded, reviewable)
                    : notStarted(StepCode.MEDICAL_EXAM, exam);
            steps.add(examStep);
        }

        List<ItemFact> signatures = byStep.get(StepCode.SIGNATURES);
        if (signatures != null) {
            int[] count = requiredCount(signatures);
            if (!concluded && examStep != null && examStep.state() != StepState.DONE) {
                // Trava legal: ninguém assina sem ASO apto (NR-7, item 7.4.3.1).
                steps.add(new Step(StepCode.SIGNATURES, StepState.BLOCKED, null, null, StepCode.MEDICAL_EXAM,
                        count[0], count[1], "NR-7"));
            } else if (!concluded && collectionStep.state() != StepState.DONE) {
                steps.add(notStarted(StepCode.SIGNATURES, signatures));
            } else {
                steps.add(itemStep(StepCode.SIGNATURES, signatures, concluded, reviewable));
            }
        }

        boolean beforeRegistrationDone = steps.stream().allMatch(s -> s.state() == StepState.DONE);
        String event = registrationEvent(in.employmentType());
        if (event != null) {
            LocalDate due = registrationDue(event, in.startDate());
            if (concluded) {
                steps.add(done(StepCode.REGISTRATION, 0, 0, due, event));
            } else if (in.status() == AdmissionStatus.WITH_ACCOUNTANT) {
                steps.add(new Step(StepCode.REGISTRATION, StepState.IN_PROGRESS, Party.ACCOUNTANT, due, null, 0, 0,
                        event));
            } else if (beforeRegistrationDone) {
                steps.add(new Step(StepCode.REGISTRATION, StepState.IN_PROGRESS, Party.HR, due, null, 0, 0, event));
            } else {
                steps.add(new Step(StepCode.REGISTRATION, StepState.NOT_STARTED, null, due, null, 0, 0, event));
            }
        }

        // Primeiro dia: abre com a admissão concluída; sem registro (PJ, temporário), abre para o RH concluir.
        if (concluded) {
            steps.add(in.today().isBefore(in.startDate())
                    ? new Step(StepCode.FIRST_DAY, StepState.IN_PROGRESS, Party.HR, in.startDate(), null, 0, 0, null)
                    : done(StepCode.FIRST_DAY, 0, 0, in.startDate(), null));
        } else if (event == null && beforeRegistrationDone && !cancelled) {
            steps.add(new Step(StepCode.FIRST_DAY, StepState.IN_PROGRESS, Party.HR, in.startDate(), null, 0, 0,
                    null));
        } else {
            steps.add(new Step(StepCode.FIRST_DAY, StepState.NOT_STARTED, null, in.startDate(), null, 0, 0, null));
        }

        if (cancelled) {
            List<Step> frozen = steps.stream().map(s -> s.state() == StepState.DONE ? s
                    : new Step(s.code(), s.state(), null, s.dueDate(), s.blockedBy(), s.resolved(), s.total(),
                            s.legalBasis())).toList();
            return new Journey(frozen, null, null);
        }
        StepCode current = steps.stream().filter(s -> s.state() != StepState.DONE).map(Step::code).findFirst()
                .orElse(null);
        return new Journey(List.copyOf(steps), current, next(steps, byStep, concluded, reviewable));
    }

    /** Prioriza o que o RH pode fazer agora; se nada, diz por quem o caminho espera. */
    private static NextAction next(List<Step> steps, Map<StepCode, List<ItemFact>> byStep, boolean concluded,
                                   boolean reviewable) {
        for (Step s : steps) {
            if (s.state() != StepState.IN_PROGRESS || s.waitingOn() != Party.HR) {
                continue;
            }
            switch (s.code()) {
                case COLLECTION, MEDICAL_EXAM, SIGNATURES -> {
                    List<ItemFact> items = byStep.getOrDefault(s.code(), List.of());
                    int toReview = reviewable ? (int) items.stream()
                            .filter(i -> i.status() == ItemStatus.SUBMITTED).count() : 0;
                    if (toReview > 0) {
                        return new NextAction(s.code(), ActionKind.REVIEW, Party.HR, toReview);
                    }
                    return new NextAction(s.code(), ActionKind.GENERATE, Party.HR, toGenerate(items));
                }
                case REGISTRATION -> {
                    return new NextAction(s.code(), ActionKind.SEND_TO_REGISTRATION, Party.HR, 0);
                }
                case FIRST_DAY -> {
                    return new NextAction(s.code(), concluded ? ActionKind.PREPARE_FIRST_DAY : ActionKind.CONCLUDE,
                            Party.HR, 0);
                }
                default -> {
                }
            }
        }
        for (Step s : steps) {
            if (s.state() != StepState.IN_PROGRESS || s.waitingOn() == null) {
                continue;
            }
            return switch (s.waitingOn()) {
                case ADMITTEE -> s.code() == StepCode.PROPOSAL
                        ? new NextAction(s.code(), ActionKind.WAIT_ACCEPTANCE, Party.ADMITTEE, 0)
                        : new NextAction(s.code(), ActionKind.WAIT_ADMITTEE, Party.ADMITTEE,
                                admitteeOwes(byStep.getOrDefault(s.code(), List.of())));
                case ACCOUNTANT -> new NextAction(s.code(), ActionKind.WAIT_REGISTRATION, Party.ACCOUNTANT, 0);
                default -> null;
            };
        }
        return null;
    }

    private static Step itemStep(StepCode code, List<ItemFact> items, boolean concluded, boolean reviewable) {
        int[] count = requiredCount(items);
        if (concluded || count[0] == count[1]) {
            return done(code, count[0], count[1], null, null);
        }
        boolean hrWork = (reviewable && items.stream().anyMatch(i -> i.status() == ItemStatus.SUBMITTED))
                || toGenerate(items) > 0;
        return new Step(code, StepState.IN_PROGRESS, hrWork ? Party.HR : Party.ADMITTEE, null, null, count[0],
                count[1], code == StepCode.MEDICAL_EXAM ? "NR-7" : null);
    }

    private static Step notStarted(StepCode code, List<ItemFact> items) {
        int[] count = requiredCount(items);
        return new Step(code, StepState.NOT_STARTED, null, null, null, count[0], count[1], null);
    }

    private static Step done(StepCode code, int resolved, int total, LocalDate due, String legalBasis) {
        return new Step(code, StepState.DONE, null, due, null, resolved, total, legalBasis);
    }

    /** [resolvidos, total] dos obrigatórios. */
    private static int[] requiredCount(List<ItemFact> items) {
        List<ItemFact> required = items.stream().filter(ItemFact::required).toList();
        int resolved = (int) required.stream().filter(i -> i.status().isResolved()).count();
        return new int[] {resolved, required.size()};
    }

    /** Documentos do RH ainda por gerar (pendentes ou devolvidos). */
    private static int toGenerate(List<ItemFact> items) {
        return (int) items.stream().filter(i -> i.kind() == RequirementKind.GENERATED_DOCUMENT)
                .filter(i -> i.status() == ItemStatus.PENDING || i.status() == ItemStatus.RETURNED).count();
    }

    /** Obrigatórios que a pessoa ainda deve (pendentes ou devolvidos, fora os documentos do RH). */
    private static int admitteeOwes(List<ItemFact> items) {
        return (int) items.stream().filter(ItemFact::required)
                .filter(i -> i.kind() != RequirementKind.GENERATED_DOCUMENT)
                .filter(i -> i.status() == ItemStatus.PENDING || i.status() == ItemStatus.RETURNED).count();
    }
}
