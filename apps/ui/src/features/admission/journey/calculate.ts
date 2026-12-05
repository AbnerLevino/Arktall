// Espelho de admission/JourneyCalculator.java, usado só pelo modo simulado (MSW). As telas nunca chamam isto: leem o
// `journey` que a API manda. Mudou lá, muda aqui; os casos de teste são os mesmos (calculate.test.ts).

import type { EmploymentType, IsoDate } from '@/api/types';
import type { AdmissionStatus, ItemStatus, RequirementKind, RequirementSection } from '../types';
import type { ActionKind, Journey, JourneyStep, NextAction, StepCode } from './types';

export interface ItemFact {
  section: RequirementSection;
  kind: RequirementKind;
  required: boolean;
  status: ItemStatus;
}

export interface JourneyInput {
  status: AdmissionStatus;
  employmentType: EmploymentType;
  startDate: IsoDate;
  inviteAccepted: boolean;
  items: ItemFact[];
  today: IsoDate;
}

const EMPLOYMENT: EmploymentType[] = ['CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE'];

export function registrationEvent(type: EmploymentType): string | null {
  if (EMPLOYMENT.includes(type)) return 'S-2200';
  return type === 'INTERN' ? 'S-2300' : null;
}

export const hasProposal = (type: EmploymentType) => type !== 'TEMPORARY';

const dayBefore = (date: IsoDate) => {
  const d = new Date(`${date}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() - 1);
  return d.toISOString().slice(0, 10);
};

const registrationDue = (event: string, start: IsoDate) => (event === 'S-2200' ? dayBefore(start) : null);

const stepOf = (section: RequirementSection): StepCode => {
  switch (section) {
    case 'HEALTH':
      return 'MEDICAL_EXAM';
    case 'CONTRACT':
      return 'SIGNATURES';
    case 'FIRST_DAY':
      return 'FIRST_DAY';
    default:
      return 'COLLECTION';
  }
};

const isResolved = (s: ItemStatus) => s === 'APPROVED' || s === 'WAIVED';

const step = (code: StepCode, state: JourneyStep['state'], extra: Partial<JourneyStep> = {}): JourneyStep => ({
  code,
  state,
  waitingOn: null,
  dueDate: null,
  blockedBy: null,
  resolved: 0,
  total: 0,
  legalBasis: null,
  ...extra,
});

function requiredCount(items: ItemFact[]) {
  const required = items.filter((i) => i.required);
  return { resolved: required.filter((i) => isResolved(i.status)).length, total: required.length };
}

const toGenerate = (items: ItemFact[]) =>
  items.filter((i) => i.kind === 'GENERATED_DOCUMENT' && (i.status === 'PENDING' || i.status === 'RETURNED')).length;

const admitteeOwes = (items: ItemFact[]) =>
  items.filter((i) => i.required && i.kind !== 'GENERATED_DOCUMENT' && (i.status === 'PENDING' || i.status === 'RETURNED')).length;

function itemStep(code: StepCode, items: ItemFact[], concluded: boolean, reviewable: boolean): JourneyStep {
  const count = requiredCount(items);
  if (concluded || count.resolved === count.total) return step(code, 'DONE', count);
  const hrWork = (reviewable && items.some((i) => i.status === 'SUBMITTED')) || toGenerate(items) > 0;
  return step(code, 'IN_PROGRESS', {
    ...count,
    waitingOn: hrWork ? 'HR' : 'ADMITTEE',
    legalBasis: code === 'MEDICAL_EXAM' ? 'NR-7' : null,
  });
}

const notStarted = (code: StepCode, items: ItemFact[]) => step(code, 'NOT_STARTED', requiredCount(items));

export function calculateJourney(input: JourneyInput): Journey {
  const byStep = new Map<StepCode, ItemFact[]>();
  for (const item of input.items) {
    const code = stepOf(item.section);
    byStep.set(code, [...(byStep.get(code) ?? []), item]);
  }
  const concluded = input.status === 'CONCLUDED';
  const cancelled = input.status === 'CANCELLED';
  // Hoje o RH só confere depois que a pessoa envia tudo; sai na fatia 4 (DEC-RH-91).
  const reviewable = input.status === 'IN_REVIEW' || input.status === 'RETURNED';

  const steps: JourneyStep[] = [];
  const proposalDone = input.inviteAccepted || concluded;
  if (hasProposal(input.employmentType)) {
    steps.push(proposalDone ? step('PROPOSAL', 'DONE') : step('PROPOSAL', 'IN_PROGRESS', { waitingOn: 'ADMITTEE' }));
  }

  const collection = byStep.get('COLLECTION') ?? [];
  const collectionStep = proposalDone ? itemStep('COLLECTION', collection, concluded, reviewable) : notStarted('COLLECTION', collection);
  steps.push(collectionStep);

  // Exame em paralelo com a coleta (DEC-RH-99).
  const exam = byStep.get('MEDICAL_EXAM');
  let examStep: JourneyStep | null = null;
  if (exam) {
    examStep = proposalDone ? itemStep('MEDICAL_EXAM', exam, concluded, reviewable) : notStarted('MEDICAL_EXAM', exam);
    steps.push(examStep);
  }

  const signatures = byStep.get('SIGNATURES');
  if (signatures) {
    if (!concluded && examStep && examStep.state !== 'DONE') {
      // Trava legal: ninguém assina sem ASO apto (NR-7, item 7.4.3.1).
      steps.push(step('SIGNATURES', 'BLOCKED', { ...requiredCount(signatures), blockedBy: 'MEDICAL_EXAM', legalBasis: 'NR-7' }));
    } else if (!concluded && collectionStep.state !== 'DONE') {
      steps.push(notStarted('SIGNATURES', signatures));
    } else {
      steps.push(itemStep('SIGNATURES', signatures, concluded, reviewable));
    }
  }

  const beforeRegistrationDone = steps.every((s) => s.state === 'DONE');
  const event = registrationEvent(input.employmentType);
  if (event) {
    const due = registrationDue(event, input.startDate);
    const base = { dueDate: due, legalBasis: event };
    if (concluded) steps.push(step('REGISTRATION', 'DONE', base));
    else if (input.status === 'WITH_ACCOUNTANT') steps.push(step('REGISTRATION', 'IN_PROGRESS', { ...base, waitingOn: 'ACCOUNTANT' }));
    else if (beforeRegistrationDone) steps.push(step('REGISTRATION', 'IN_PROGRESS', { ...base, waitingOn: 'HR' }));
    else steps.push(step('REGISTRATION', 'NOT_STARTED', base));
  }

  const firstDay = { dueDate: input.startDate };
  if (concluded) {
    steps.push(input.today < input.startDate ? step('FIRST_DAY', 'IN_PROGRESS', { ...firstDay, waitingOn: 'HR' }) : step('FIRST_DAY', 'DONE', firstDay));
  } else if (!event && beforeRegistrationDone && !cancelled) {
    steps.push(step('FIRST_DAY', 'IN_PROGRESS', { ...firstDay, waitingOn: 'HR' }));
  } else {
    steps.push(step('FIRST_DAY', 'NOT_STARTED', firstDay));
  }

  if (cancelled) {
    return { steps: steps.map((s) => (s.state === 'DONE' ? s : { ...s, waitingOn: null })), current: null, next: null };
  }
  const current = steps.find((s) => s.state !== 'DONE')?.code ?? null;
  return { steps, current, next: nextAction(steps, byStep, concluded, reviewable) };
}

function nextAction(steps: JourneyStep[], byStep: Map<StepCode, ItemFact[]>, concluded: boolean, reviewable: boolean): NextAction | null {
  const action = (s: JourneyStep, kind: ActionKind, count = 0): NextAction => ({ step: s.code, kind, party: s.waitingOn!, count });
  for (const s of steps) {
    if (s.state !== 'IN_PROGRESS' || s.waitingOn !== 'HR') continue;
    if (s.code === 'COLLECTION' || s.code === 'MEDICAL_EXAM' || s.code === 'SIGNATURES') {
      const items = byStep.get(s.code) ?? [];
      const toReview = reviewable ? items.filter((i) => i.status === 'SUBMITTED').length : 0;
      return toReview > 0 ? action(s, 'REVIEW', toReview) : action(s, 'GENERATE', toGenerate(items));
    }
    if (s.code === 'REGISTRATION') return action(s, 'SEND_TO_REGISTRATION');
    if (s.code === 'FIRST_DAY') return action(s, concluded ? 'PREPARE_FIRST_DAY' : 'CONCLUDE');
  }
  for (const s of steps) {
    if (s.state !== 'IN_PROGRESS' || !s.waitingOn) continue;
    if (s.waitingOn === 'ADMITTEE') {
      return s.code === 'PROPOSAL' ? action(s, 'WAIT_ACCEPTANCE') : action(s, 'WAIT_ADMITTEE', admitteeOwes(byStep.get(s.code) ?? []));
    }
    if (s.waitingOn === 'ACCOUNTANT') return action(s, 'WAIT_REGISTRATION');
    return null;
  }
  return null;
}
