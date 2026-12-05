// O caminho da admissão (DEC-RH-99, DEC-RH-107), espelhando admission/Journey.java. A API manda pronto; as telas só
// desenham. No modo simulado, calculate.ts faz o mesmo cálculo do JourneyCalculator.java.

import type { IsoDate } from '@/api/types';

/** Etapas canônicas, na ordem. */
export type StepCode = 'PROPOSAL' | 'COLLECTION' | 'MEDICAL_EXAM' | 'SIGNATURES' | 'REGISTRATION' | 'FIRST_DAY';

/** BLOCKED = trava legal (ex.: assinar sem ASO apto); NOT_STARTED = espera etapas anteriores. */
export type StepState = 'NOT_STARTED' | 'IN_PROGRESS' | 'BLOCKED' | 'DONE';

/** Com quem está a etapa ("com quem", DEC-RH-97). */
export type Party = 'HR' | 'ADMITTEE' | 'ACCOUNTANT' | 'MANAGER';

export type ActionKind =
  | 'WAIT_ACCEPTANCE'
  | 'REVIEW'
  | 'GENERATE'
  | 'WAIT_ADMITTEE'
  | 'SEND_TO_REGISTRATION'
  | 'WAIT_REGISTRATION'
  | 'CONCLUDE'
  | 'PREPARE_FIRST_DAY';

export interface JourneyStep {
  code: StepCode;
  state: StepState;
  /** Com quem está; null quando concluída ou parada esperando etapa anterior. */
  waitingOn: Party | null;
  /** Prazo calculado, nunca digitado. */
  dueDate: IsoDate | null;
  /** Etapa que trava esta (só com BLOCKED). */
  blockedBy: StepCode | null;
  /** Obrigatórios resolvidos e total da etapa. */
  resolved: number;
  total: number;
  /** Base legal mostrável (ex.: "S-2200", "NR-7"). */
  legalBasis: string | null;
}

export interface NextAction {
  step: StepCode;
  kind: ActionKind;
  party: Party;
  /** Quantos itens a ação envolve; 0 quando não se aplica. */
  count: number;
}

export interface Journey {
  steps: JourneyStep[];
  /** Primeira etapa não concluída; null quando terminou ou foi cancelada. */
  current: StepCode | null;
  /** O próximo passo, priorizando o que o RH pode fazer agora. */
  next: NextAction | null;
}
