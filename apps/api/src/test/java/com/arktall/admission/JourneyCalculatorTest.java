package com.arktall.admission;

import com.arktall.admission.Journey.ActionKind;
import com.arktall.admission.Journey.Party;
import com.arktall.admission.Journey.Step;
import com.arktall.admission.Journey.StepCode;
import com.arktall.admission.Journey.StepState;
import com.arktall.admission.JourneyCalculator.Input;
import com.arktall.admission.JourneyCalculator.ItemFact;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.admission.requirement.RequirementSection;
import com.arktall.membership.contract.EmploymentType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.arktall.admission.ItemStatus.APPROVED;
import static com.arktall.admission.ItemStatus.PENDING;
import static com.arktall.admission.ItemStatus.RETURNED;
import static com.arktall.admission.ItemStatus.SUBMITTED;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Casos do caminho da admissão. Os mesmos casos, com os mesmos nomes, estão em
 * {@code apps/ui/src/features/admission/journey/calculate.test.ts}: mudou aqui, muda lá.
 */
class JourneyCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);
    private static final LocalDate START = LocalDate.of(2026, 12, 10);

    private static ItemFact form(RequirementSection s, ItemStatus st) {
        return new ItemFact(s, RequirementKind.FORM_SECTION, true, st);
    }

    private static ItemFact file(RequirementSection s, ItemStatus st) {
        return new ItemFact(s, RequirementKind.FILE, true, st);
    }

    private static ItemFact generated(ItemStatus st) {
        return new ItemFact(RequirementSection.CONTRACT, RequirementKind.GENERATED_DOCUMENT, true, st);
    }

    /** Itens de uma CLT: ficha, um documento, ASO, contrato gerado e orientações (opcional). */
    private static List<ItemFact> clt(ItemStatus collection, ItemStatus aso, ItemStatus contract) {
        return List.of(form(RequirementSection.PERSONAL, collection), file(RequirementSection.DOCUMENTS, collection),
                file(RequirementSection.HEALTH, aso), generated(contract),
                new ItemFact(RequirementSection.FIRST_DAY, RequirementKind.ACKNOWLEDGEMENT, false, PENDING));
    }

    private static Journey calc(AdmissionStatus status, EmploymentType type, boolean accepted, List<ItemFact> items) {
        return JourneyCalculator.calculate(new Input(status, type, START, accepted, items, rules(type), false, TODAY));
    }

    /** As mesmas regras do seed da V23 (contract_step_rule). */
    static ContractCombos.StepRules rules(EmploymentType type) {
        if (type.isEmployment()) {
            return new ContractCombos.StepRules(true, "S-2200", 1);
        }
        return switch (type) {
            case INTERN -> new ContractCombos.StepRules(true, "S-2300", null);
            case TEMPORARY -> new ContractCombos.StepRules(false, null, null);
            default -> new ContractCombos.StepRules(true, null, null);
        };
    }

    private static List<StepCode> codes(Journey j) {
        return j.steps().stream().map(Step::code).toList();
    }

    private static Step step(Journey j, StepCode code) {
        return j.steps().stream().filter(s -> s.code() == code).findFirst().orElseThrow();
    }

    @Test
    void cltHasAllSixStepsAndWaitsForAcceptance() {
        Journey j = calc(AdmissionStatus.AWAITING_ADMITTEE, EmploymentType.CLT, false, clt(PENDING, PENDING, PENDING));

        assertThat(codes(j)).containsExactly(StepCode.PROPOSAL, StepCode.COLLECTION, StepCode.MEDICAL_EXAM,
                StepCode.SIGNATURES, StepCode.REGISTRATION, StepCode.FIRST_DAY);
        assertThat(j.current()).isEqualTo(StepCode.PROPOSAL);
        assertThat(step(j, StepCode.COLLECTION).state()).isEqualTo(StepState.NOT_STARTED);
        assertThat(j.next().kind()).isEqualTo(ActionKind.WAIT_ACCEPTANCE);
        assertThat(j.next().party()).isEqualTo(Party.ADMITTEE);
    }

    @Test
    void contractorHasNoExamNorRegistration() {
        List<ItemFact> items = List.of(form(RequirementSection.PERSONAL, PENDING), generated(PENDING));
        Journey j = calc(AdmissionStatus.AWAITING_ADMITTEE, EmploymentType.CONTRACTOR, true, items);

        assertThat(codes(j)).containsExactly(StepCode.PROPOSAL, StepCode.COLLECTION, StepCode.SIGNATURES,
                StepCode.FIRST_DAY);
    }

    @Test
    void temporaryHasNoProposal() {
        Journey j = calc(AdmissionStatus.AWAITING_ADMITTEE, EmploymentType.TEMPORARY, false,
                List.of(form(RequirementSection.PERSONAL, PENDING)));

        assertThat(codes(j)).containsExactly(StepCode.COLLECTION, StepCode.FIRST_DAY);
        assertThat(j.current()).isEqualTo(StepCode.COLLECTION);
    }

    @Test
    void internRegistersWithS2300WithoutDueDate() {
        Journey j = calc(AdmissionStatus.AWAITING_ADMITTEE, EmploymentType.INTERN, true,
                List.of(form(RequirementSection.PERSONAL, PENDING), generated(PENDING)));

        Step registration = step(j, StepCode.REGISTRATION);
        assertThat(registration.legalBasis()).isEqualTo("S-2300");
        assertThat(registration.dueDate()).isNull();
        assertThat(codes(j)).doesNotContain(StepCode.MEDICAL_EXAM);
    }

    @Test
    void examRunsInParallelWithCollection() {
        Journey j = calc(AdmissionStatus.AWAITING_ADMITTEE, EmploymentType.CLT, true, clt(PENDING, PENDING, PENDING));

        assertThat(step(j, StepCode.COLLECTION).state()).isEqualTo(StepState.IN_PROGRESS);
        assertThat(step(j, StepCode.MEDICAL_EXAM).state()).isEqualTo(StepState.IN_PROGRESS);
    }

    @Test
    void signaturesAreBlockedWithoutAso() {
        Journey j = calc(AdmissionStatus.IN_REVIEW, EmploymentType.CLT, true, clt(APPROVED, SUBMITTED, PENDING));

        Step signatures = step(j, StepCode.SIGNATURES);
        assertThat(signatures.state()).isEqualTo(StepState.BLOCKED);
        assertThat(signatures.blockedBy()).isEqualTo(StepCode.MEDICAL_EXAM);
        assertThat(j.next().step()).isEqualTo(StepCode.MEDICAL_EXAM);
        assertThat(j.next().kind()).isEqualTo(ActionKind.REVIEW);
        assertThat(j.next().count()).isEqualTo(1);
    }

    @Test
    void hrReviewComesBeforeWaitingForThePerson() {
        List<ItemFact> items = new ArrayList<>(clt(SUBMITTED, PENDING, PENDING));
        items.set(1, file(RequirementSection.DOCUMENTS, RETURNED));
        Journey j = calc(AdmissionStatus.RETURNED, EmploymentType.CLT, true, items);

        assertThat(step(j, StepCode.COLLECTION).waitingOn()).isEqualTo(Party.HR);
        assertThat(j.next().kind()).isEqualTo(ActionKind.REVIEW);
        assertThat(j.next().count()).isEqualTo(1);
    }

    @Test
    void hrReviewsItemsAsTheyArrive() {
        Journey j = calc(AdmissionStatus.AWAITING_ADMITTEE, EmploymentType.CLT, true,
                clt(SUBMITTED, PENDING, PENDING));

        assertThat(step(j, StepCode.COLLECTION).waitingOn()).isEqualTo(Party.HR);
        assertThat(j.next().kind()).isEqualTo(ActionKind.REVIEW);
        assertThat(j.next().count()).isEqualTo(2);
    }

    @Test
    void readyCltGoesToRegistrationDueTheDayBeforeStart() {
        Journey j = calc(AdmissionStatus.IN_REVIEW, EmploymentType.CLT, true, clt(APPROVED, APPROVED, APPROVED));

        Step registration = step(j, StepCode.REGISTRATION);
        assertThat(registration.state()).isEqualTo(StepState.IN_PROGRESS);
        assertThat(registration.waitingOn()).isEqualTo(Party.HR);
        assertThat(registration.dueDate()).isEqualTo(LocalDate.of(2026, 12, 9));
        assertThat(j.next().kind()).isEqualTo(ActionKind.SEND_TO_REGISTRATION);
    }

    @Test
    void withAccountantWaitsForTheRegistration() {
        Journey j = calc(AdmissionStatus.WITH_ACCOUNTANT, EmploymentType.CLT, true, clt(APPROVED, APPROVED, APPROVED));

        assertThat(step(j, StepCode.REGISTRATION).waitingOn()).isEqualTo(Party.ACCOUNTANT);
        assertThat(j.next().kind()).isEqualTo(ActionKind.WAIT_REGISTRATION);
    }

    @Test
    void readyContractorIsConcludedByHr() {
        List<ItemFact> items = List.of(form(RequirementSection.PERSONAL, APPROVED), generated(APPROVED));
        Journey j = calc(AdmissionStatus.IN_REVIEW, EmploymentType.CONTRACTOR, true, items);

        assertThat(j.current()).isEqualTo(StepCode.FIRST_DAY);
        assertThat(j.next().kind()).isEqualTo(ActionKind.CONCLUDE);
    }

    @Test
    void concludedBeforeStartPreparesFirstDay() {
        Journey j = calc(AdmissionStatus.CONCLUDED, EmploymentType.CLT, true, clt(APPROVED, APPROVED, APPROVED));

        assertThat(j.current()).isEqualTo(StepCode.FIRST_DAY);
        assertThat(j.next().kind()).isEqualTo(ActionKind.PREPARE_FIRST_DAY);
    }

    @Test
    void cancelledHasNoCurrentNorNext() {
        Journey j = calc(AdmissionStatus.CANCELLED, EmploymentType.CLT, true, clt(SUBMITTED, PENDING, PENDING));

        assertThat(j.current()).isNull();
        assertThat(j.next()).isNull();
        assertThat(j.steps()).allMatch(s -> s.waitingOn() == null);
    }

    @Test
    void generatedDocumentWaitsForThePersonToSign() {
        List<ItemFact> items = List.of(form(RequirementSection.PERSONAL, APPROVED),
                new ItemFact(RequirementSection.CONTRACT, RequirementKind.GENERATED_DOCUMENT, true, SUBMITTED, true));
        Journey j = calc(AdmissionStatus.IN_REVIEW, EmploymentType.CONTRACTOR, true, items);

        assertThat(step(j, StepCode.SIGNATURES).waitingOn()).isEqualTo(Party.ADMITTEE);
        assertThat(j.next().kind()).isEqualTo(ActionKind.WAIT_ADMITTEE);
        assertThat(j.next().count()).isEqualTo(1);
    }

    @Test
    void receiptClosesRegistrationAndHrConcludes() {
        Journey j = JourneyCalculator.calculate(new Input(AdmissionStatus.WITH_ACCOUNTANT, EmploymentType.CLT, START,
                true, clt(APPROVED, APPROVED, APPROVED), rules(EmploymentType.CLT), true, TODAY));

        assertThat(step(j, StepCode.REGISTRATION).state()).isEqualTo(StepState.DONE);
        assertThat(j.next().kind()).isEqualTo(ActionKind.CONCLUDE);
    }
}
