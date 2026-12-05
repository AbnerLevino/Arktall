// Combos de contrato e cargos simulados (DEC-RH-100): as mesmas regras do ContractCombos.java e o mesmo seed da
// V23 (contract_step_rule). Mudou lá, muda aqui. Estado da empresa (política e cargos) no localStorage.

import type { EmploymentType } from '@/api/types';
import type { StepRules } from '@/features/admission/journey/calculate';
import { stepOf } from '@/features/admission/journey/calculate';
import type { StepCode } from '@/features/admission/journey/types';
import type { ComboResponse, ComboStep, JobPositionResponse, StepMode, UpdateComboRequest } from '@/features/admission/types';
import { forType } from './catalog';
import { MockError } from './errors';

interface Rule {
  types: EmploymentType[];
  step: StepCode;
  mode: StepMode;
  defaultOn: boolean;
  esocialEvent: string | null;
  dueDays: number | null;
  legalBasis: string;
}

const EMP: EmploymentType[] = ['CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE'];
const ALL: EmploymentType[] = [...EMP, 'INTERN', 'TEMPORARY', 'CONTRACTOR'];
export const EMPLOYMENT_TYPES = ALL;

const RULES: Rule[] = [
  { types: ALL.filter((t) => t !== 'TEMPORARY'), step: 'PROPOSAL', mode: 'REQUIRED', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'Termos combinados antes da coleta' },
  { types: ALL, step: 'COLLECTION', mode: 'REQUIRED', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'Ficha e documentos da pessoa' },
  { types: EMP, step: 'MEDICAL_EXAM', mode: 'REQUIRED', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'NR-7, item 7.4.3.1: exame admissional antes de assumir as atividades' },
  { types: ['INTERN'], step: 'MEDICAL_EXAM', mode: 'OPTIONAL', defaultOn: false, esocialEvent: null, dueDays: null, legalBasis: 'Estágio: exame é política da empresa (Lei 11.788/2008, art. 14)' },
  { types: ['CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM'], step: 'SIGNATURES', mode: 'REQUIRED', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'Contrato de trabalho (CLT art. 443)' },
  { types: ['APPRENTICE'], step: 'SIGNATURES', mode: 'REQUIRED', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'Contrato de aprendizagem (CLT art. 428)' },
  { types: ['INTERN'], step: 'SIGNATURES', mode: 'REQUIRED', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'Termo de compromisso: estudante, empresa e escola (Lei 11.788/2008, art. 3º)' },
  { types: ['CONTRACTOR'], step: 'SIGNATURES', mode: 'REQUIRED', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'Contrato de prestação de serviços (CC art. 593)' },
  { types: ['TEMPORARY'], step: 'SIGNATURES', mode: 'OPTIONAL', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'Temporário: contrato é da agência; aqui só os termos da empresa (Lei 6.019/1974)' },
  { types: EMP, step: 'REGISTRATION', mode: 'REQUIRED', defaultOn: true, esocialEvent: 'S-2200', dueDays: 1, legalBasis: 'eSocial S-2200: até o dia anterior ao início' },
  { types: ['INTERN'], step: 'REGISTRATION', mode: 'REQUIRED', defaultOn: true, esocialEvent: 'S-2300', dueDays: null, legalBasis: 'eSocial S-2300 (trabalhador sem vínculo): prazo a validar com contador' },
  { types: ALL, step: 'FIRST_DAY', mode: 'REQUIRED', defaultOn: true, esocialEvent: null, dueDays: null, legalBasis: 'Preparação do primeiro dia' },
];

const STEP_ORDER: StepCode[] = ['PROPOSAL', 'COLLECTION', 'MEDICAL_EXAM', 'SIGNATURES', 'REGISTRATION', 'FIRST_DAY'];
const rulesOf = (type: EmploymentType) =>
  RULES.filter((r) => r.types.includes(type)).sort((a, b) => STEP_ORDER.indexOf(a.step) - STEP_ORDER.indexOf(b.step));

interface Setting {
  enabled: boolean;
  medicalExam: boolean | null;
  signatures: boolean | null;
  trialFirstDays: number | null;
  trialSecondDays: number | null;
}

interface State {
  settings: Record<string, Partial<Record<EmploymentType, Setting>>>;
  positions: Record<string, JobPositionResponse[]>;
}

const KEY = 'arktall.mock.combos.v1';

function storage(): Storage | null {
  try {
    return typeof localStorage === 'undefined' ? null : localStorage;
  } catch {
    return null;
  }
}

let state: State = (() => {
  const raw = storage()?.getItem(KEY);
  return raw ? (JSON.parse(raw) as State) : { settings: {}, positions: {} };
})();

const save = () => storage()?.setItem(KEY, JSON.stringify(state));

/** Volta ao estado inicial (testes). */
export function resetCombos() {
  state = { settings: {}, positions: {} };
  save();
}

const isActive = (rule: Rule, s: Setting | undefined) => {
  if (rule.mode === 'REQUIRED') return true;
  const chosen = rule.step === 'MEDICAL_EXAM' ? s?.medicalExam : rule.step === 'SIGNATURES' ? s?.signatures : null;
  return chosen ?? rule.defaultOn;
};

export function comboFor(companyId: string, type: EmploymentType): ComboResponse {
  const s = state.settings[companyId]?.[type];
  const steps: ComboStep[] = rulesOf(type).map((r) => ({
    code: r.step,
    mode: r.mode,
    active: isActive(r, s),
    esocialEvent: r.esocialEvent,
    dueDaysBeforeStart: r.dueDays,
    legalBasis: r.legalBasis,
  }));
  const active = new Set(steps.filter((x) => x.active).map((x) => x.code));
  const trial = type === 'CLT_TRIAL';
  return {
    employmentType: type,
    enabled: s?.enabled ?? true,
    steps,
    requirements: forType(type)
      .filter((r) => active.has(stepOf(r.section)))
      .map((r) => ({ code: r.code, label: r.label, section: r.section, kind: r.kind, required: r.required, step: stepOf(r.section) })),
    trialFirstDays: trial ? (s?.trialFirstDays ?? 45) : null,
    trialSecondDays: trial ? (s?.trialFirstDays != null ? (s.trialSecondDays ?? 0) : 45) : null,
  };
}

export const listCombos = (companyId: string) => ALL.map((t) => comboFor(companyId, t));

export function stepRules(type: EmploymentType): StepRules {
  const rules = rulesOf(type);
  const registration = rules.find((r) => r.step === 'REGISTRATION');
  return {
    proposal: rules.some((r) => r.step === 'PROPOSAL'),
    registrationEvent: registration?.esocialEvent ?? null,
    registrationDueDaysBefore: registration?.dueDays ?? null,
  };
}

export function updateCombo(companyId: string, type: EmploymentType, body: UpdateComboRequest): ComboResponse {
  const rules = rulesOf(type);
  const optional = (step: StepCode, value: boolean | null | undefined, what: string) => {
    if (value == null) return;
    const rule = rules.find((r) => r.step === step);
    if (!rule || rule.mode !== 'OPTIONAL') {
      throw new MockError(422, `Neste tipo de contrato a empresa não decide ${what}: ${rule ? 'a lei ou o contrato exigem.' : 'a etapa não existe.'}`);
    }
  };
  optional('MEDICAL_EXAM', body.medicalExam, 'o exame admissional');
  optional('SIGNATURES', body.signatures, 'as assinaturas');
  const trial = type === 'CLT_TRIAL';
  if (!trial && (body.trialFirstDays != null || body.trialSecondDays != null)) {
    throw new MockError(422, 'Os prazos de experiência só valem para o contrato de experiência.');
  }
  if (trial && body.trialFirstDays != null) {
    const second = body.trialSecondDays ?? 0;
    if (body.trialFirstDays < 1 || second < 0 || body.trialFirstDays + second > 90) {
      throw new MockError(422, 'A experiência tem no máximo 90 dias, somando o primeiro período e a prorrogação.');
    }
  }
  if (!body.enabled && !listCombos(companyId).some((c) => c.employmentType !== type && c.enabled)) {
    throw new MockError(422, 'A empresa precisa usar ao menos um tipo de contrato.');
  }
  state.settings[companyId] = {
    ...state.settings[companyId],
    [type]: {
      enabled: body.enabled,
      medicalExam: body.medicalExam ?? null,
      signatures: body.signatures ?? null,
      trialFirstDays: body.trialFirstDays ?? null,
      trialSecondDays: body.trialSecondDays ?? null,
    },
  };
  save();
  return comboFor(companyId, type);
}

// ---------- cargos ----------

const DEFAULT_POSITIONS: Omit<JobPositionResponse, 'id'>[] = [
  { name: 'Dev backend', family: 'Desenvolvimento' },
  { name: 'Dev front-end', family: 'Desenvolvimento' },
  { name: 'Designer de produto', family: 'Produto' },
  { name: 'Analista de suporte', family: 'Atendimento' },
  { name: 'Executivo de vendas', family: 'Comercial' },
];

export function listPositions(companyId: string): JobPositionResponse[] {
  if (!state.positions[companyId]) {
    state.positions[companyId] = DEFAULT_POSITIONS.map((p, i) => ({ ...p, id: `pos-${companyId.slice(0, 6)}-${i}` }));
    save();
  }
  return [...state.positions[companyId]].sort(
    (a, b) => (a.family ?? '').localeCompare(b.family ?? '') || a.name.localeCompare(b.name),
  );
}

export function createPosition(companyId: string, body: { name?: string; family?: string | null }): JobPositionResponse {
  const name = body.name?.trim() ?? '';
  if (!name) throw new MockError(422, 'Informe o nome do cargo.');
  const list = listPositions(companyId);
  if (list.some((p) => p.name.toLowerCase() === name.toLowerCase())) throw new MockError(409, 'Já existe um cargo com esse nome.');
  const created = { id: `pos-${Math.random().toString(36).slice(2, 10)}`, name, family: body.family?.trim() || null };
  state.positions[companyId] = [...(state.positions[companyId] ?? []), created];
  save();
  return created;
}

export function positionIn(companyId: string, id: string): JobPositionResponse {
  const p = listPositions(companyId).find((x) => x.id === id);
  if (!p) throw new MockError(404, 'Cargo não encontrado.');
  return p;
}
