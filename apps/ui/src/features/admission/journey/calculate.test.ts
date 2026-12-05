// Mesmos casos, com os mesmos nomes, de apps/api/.../admission/JourneyCalculatorTest.java: mudou lá, muda aqui.

import { describe, expect, it } from 'vitest';
import type { EmploymentType } from '@/api/types';
import type { AdmissionStatus, ItemStatus, RequirementSection } from '../types';
import { calculateJourney, type ItemFact, type StepRules } from './calculate';
import type { Journey, StepCode } from './types';

const TODAY = '2026-12-05';
const START = '2026-12-10';

const form = (section: RequirementSection, status: ItemStatus): ItemFact => ({ section, kind: 'FORM_SECTION', required: true, status });
const file = (section: RequirementSection, status: ItemStatus): ItemFact => ({ section, kind: 'FILE', required: true, status });
const generated = (status: ItemStatus): ItemFact => ({ section: 'CONTRACT', kind: 'GENERATED_DOCUMENT', required: true, status });

const clt = (collection: ItemStatus, aso: ItemStatus, contract: ItemStatus): ItemFact[] => [
  form('PERSONAL', collection),
  file('DOCUMENTS', collection),
  file('HEALTH', aso),
  generated(contract),
  { section: 'FIRST_DAY', kind: 'ACKNOWLEDGEMENT', required: false, status: 'PENDING' },
];

/** As mesmas regras do seed da V23 (contract_step_rule). */
const rules = (type: EmploymentType): StepRules => {
  if (['CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE'].includes(type)) return { proposal: true, registrationEvent: 'S-2200', registrationDueDaysBefore: 1 };
  if (type === 'INTERN') return { proposal: true, registrationEvent: 'S-2300', registrationDueDaysBefore: null };
  return { proposal: type !== 'TEMPORARY', registrationEvent: null, registrationDueDaysBefore: null };
};

const calc = (status: AdmissionStatus, employmentType: EmploymentType, inviteAccepted: boolean, items: ItemFact[]) =>
  calculateJourney({ status, employmentType, startDate: START, inviteAccepted, items, rules: rules(employmentType), today: TODAY });

const codes = (j: Journey) => j.steps.map((s) => s.code);
const step = (j: Journey, code: StepCode) => j.steps.find((s) => s.code === code)!;

describe('calculateJourney', () => {
  it('cltHasAllSixStepsAndWaitsForAcceptance', () => {
    const j = calc('AWAITING_ADMITTEE', 'CLT', false, clt('PENDING', 'PENDING', 'PENDING'));
    expect(codes(j)).toEqual(['PROPOSAL', 'COLLECTION', 'MEDICAL_EXAM', 'SIGNATURES', 'REGISTRATION', 'FIRST_DAY']);
    expect(j.current).toBe('PROPOSAL');
    expect(step(j, 'COLLECTION').state).toBe('NOT_STARTED');
    expect(j.next).toMatchObject({ kind: 'WAIT_ACCEPTANCE', party: 'ADMITTEE' });
  });

  it('contractorHasNoExamNorRegistration', () => {
    const j = calc('AWAITING_ADMITTEE', 'CONTRACTOR', true, [form('PERSONAL', 'PENDING'), generated('PENDING')]);
    expect(codes(j)).toEqual(['PROPOSAL', 'COLLECTION', 'SIGNATURES', 'FIRST_DAY']);
  });

  it('temporaryHasNoProposal', () => {
    const j = calc('AWAITING_ADMITTEE', 'TEMPORARY', false, [form('PERSONAL', 'PENDING')]);
    expect(codes(j)).toEqual(['COLLECTION', 'FIRST_DAY']);
    expect(j.current).toBe('COLLECTION');
  });

  it('internRegistersWithS2300WithoutDueDate', () => {
    const j = calc('AWAITING_ADMITTEE', 'INTERN', true, [form('PERSONAL', 'PENDING'), generated('PENDING')]);
    expect(step(j, 'REGISTRATION')).toMatchObject({ legalBasis: 'S-2300', dueDate: null });
    expect(codes(j)).not.toContain('MEDICAL_EXAM');
  });

  it('examRunsInParallelWithCollection', () => {
    const j = calc('AWAITING_ADMITTEE', 'CLT', true, clt('PENDING', 'PENDING', 'PENDING'));
    expect(step(j, 'COLLECTION').state).toBe('IN_PROGRESS');
    expect(step(j, 'MEDICAL_EXAM').state).toBe('IN_PROGRESS');
  });

  it('signaturesAreBlockedWithoutAso', () => {
    const j = calc('IN_REVIEW', 'CLT', true, clt('APPROVED', 'SUBMITTED', 'PENDING'));
    expect(step(j, 'SIGNATURES')).toMatchObject({ state: 'BLOCKED', blockedBy: 'MEDICAL_EXAM' });
    expect(j.next).toMatchObject({ step: 'MEDICAL_EXAM', kind: 'REVIEW', count: 1 });
  });

  it('hrReviewComesBeforeWaitingForThePerson', () => {
    const items = clt('SUBMITTED', 'PENDING', 'PENDING');
    items[1] = file('DOCUMENTS', 'RETURNED');
    const j = calc('RETURNED', 'CLT', true, items);
    expect(step(j, 'COLLECTION').waitingOn).toBe('HR');
    expect(j.next).toMatchObject({ kind: 'REVIEW', count: 1 });
  });

  it('hrReviewsItemsAsTheyArrive', () => {
    const j = calc('AWAITING_ADMITTEE', 'CLT', true, clt('SUBMITTED', 'PENDING', 'PENDING'));
    expect(step(j, 'COLLECTION').waitingOn).toBe('HR');
    expect(j.next).toMatchObject({ kind: 'REVIEW', count: 2 });
  });

  it('readyCltGoesToRegistrationDueTheDayBeforeStart', () => {
    const j = calc('IN_REVIEW', 'CLT', true, clt('APPROVED', 'APPROVED', 'APPROVED'));
    expect(step(j, 'REGISTRATION')).toMatchObject({ state: 'IN_PROGRESS', waitingOn: 'HR', dueDate: '2026-12-09' });
    expect(j.next?.kind).toBe('SEND_TO_REGISTRATION');
  });

  it('withAccountantWaitsForTheRegistration', () => {
    const j = calc('WITH_ACCOUNTANT', 'CLT', true, clt('APPROVED', 'APPROVED', 'APPROVED'));
    expect(step(j, 'REGISTRATION').waitingOn).toBe('ACCOUNTANT');
    expect(j.next?.kind).toBe('WAIT_REGISTRATION');
  });

  it('readyContractorIsConcludedByHr', () => {
    const j = calc('IN_REVIEW', 'CONTRACTOR', true, [form('PERSONAL', 'APPROVED'), generated('APPROVED')]);
    expect(j.current).toBe('FIRST_DAY');
    expect(j.next?.kind).toBe('CONCLUDE');
  });

  it('concludedBeforeStartPreparesFirstDay', () => {
    const j = calc('CONCLUDED', 'CLT', true, clt('APPROVED', 'APPROVED', 'APPROVED'));
    expect(j.current).toBe('FIRST_DAY');
    expect(j.next?.kind).toBe('PREPARE_FIRST_DAY');
  });

  it('cancelledHasNoCurrentNorNext', () => {
    const j = calc('CANCELLED', 'CLT', true, clt('SUBMITTED', 'PENDING', 'PENDING'));
    expect(j.current).toBeNull();
    expect(j.next).toBeNull();
    expect(j.steps.every((s) => s.waitingOn === null)).toBe(true);
  });

  it('generatedDocumentWaitsForThePersonToSign', () => {
    const items: ItemFact[] = [form('PERSONAL', 'APPROVED'), { section: 'CONTRACT', kind: 'GENERATED_DOCUMENT', required: true, status: 'SUBMITTED', awaitingSignature: true }];
    const j = calc('IN_REVIEW', 'CONTRACTOR', true, items);
    expect(step(j, 'SIGNATURES').waitingOn).toBe('ADMITTEE');
    expect(j.next).toMatchObject({ kind: 'WAIT_ADMITTEE', count: 1 });
  });

  it('receiptClosesRegistrationAndHrConcludes', () => {
    const j = calculateJourney({ status: 'WITH_ACCOUNTANT', employmentType: 'CLT', startDate: START, inviteAccepted: true, items: clt('APPROVED', 'APPROVED', 'APPROVED'), rules: rules('CLT'), registrationReceived: true, today: TODAY });
    expect(step(j, 'REGISTRATION').state).toBe('DONE');
    expect(j.next?.kind).toBe('CONCLUDE');
  });
});
