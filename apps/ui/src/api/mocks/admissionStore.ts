// "Servidor de mentira" da admissão: as mesmas regras do backend (AdmissionStateMachine, AdmissionAccess,
// AdmissionViews, validações principais) num estado em memória, gravado no localStorage para sobreviver à troca de
// persona (que recarrega a página). Puro: sem MSW, testável no Vitest. Os handlers ficam em admissionHandlers.ts.

import { calculateJourney } from '@/features/admission/journey/calculate';
import { comboFor, positionIn, stepRules } from './comboStore';
import { MockError } from './errors';
import type { EmploymentType, MemberResponse, MembershipRole } from '@/api/types';
import type {
  AdmissionDetail,
  AdmissionDocument,
  AdmissionHome,
  AdmissionItem,
  AdmissionStatus,
  AdmissionSummary,
  FormCode,
  InvitePreview,
  ExamView,
  GroupResponse,
  GroupStartedResponse,
  JobLevel,
  StartGroupRequest,
  ItemStatus,
  Progress,
  RecordView,
  StartAdmissionRequest,
  TimelineEntry,
} from '@/features/admission/types';
import { byCode, SECTION_ORDER } from './catalog';
import { companies, departmentManagers, members } from './data';
import { makeZip } from './zip';

export { MockError };

type Audience = 'HR' | 'MANAGER' | 'ADMITTEE';

interface StoredItem {
  id: string;
  code: string;
  required: boolean;
  status: ItemStatus;
  returnComment: string | null;
  /** Marcado para devolver no próximo lote (DEC-RH-91). */
  returnDraft?: string | null;
  submittedBy?: 'ADMITTEE' | 'HR' | null;
  /** Documento gerado aceito pela pessoa (fatia 5). */
  acknowledgedDocumentId?: string | null;
  waiveReason: string | null;
  submittedAt: string | null;
  reviewedAt: string | null;
  acknowledgedAt: string | null;
}

interface StoredDoc extends AdmissionDocument {
  itemId: string;
}

interface StoredAdmission {
  id: string;
  companyId: string;
  membershipId: string | null;
  inviteeName: string;
  inviteeEmail: string;
  status: AdmissionStatus;
  role: MembershipRole;
  employmentType: EmploymentType;
  jobTitle: string | null;
  departmentId: string | null;
  managerMembershipId: string | null;
  startDate: string;
  endDate: string | null;
  salaryAmount: number | null;
  weeklyHours: number | null;
  contractValue: number | null;
  firstDayNotes: string | null;
  jobPositionId?: string | null;
  jobLevel?: JobLevel | null;
  groupId?: string | null;
  exam?: ExamView | null;
  registration?: { taskId: string; status: 'OPEN' | 'DONE' | 'CANCELLED'; dueDate: string | null; receiptFileId: string | null; receivedAt: string | null } | null;
  createdAt: string;
  submittedAt: string | null;
  exportedAt: string | null;
  concludedAt: string | null;
  cancelledAt: string | null;
  cancelReason: string | null;
  items: StoredItem[];
  documents: StoredDoc[];
  timeline: TimelineEntry[];
  invite: { token: string; createdAt: string; expiresAt: string; usedAt: string | null; revoked: boolean } | null;
}

interface StoredRecord {
  personal: Record<string, string | null> | null;
  sensitive: RecordView['sensitive'];
  bankAccount: RecordView['bankAccount'];
  dependents: RecordView['dependents'];
  noDependents: boolean | null;
  transportVoucherOptIn: boolean | null;
}

interface StoredGroup {
  id: string;
  companyId: string;
  name: string;
  employmentType: EmploymentType;
  startDate: string;
}

interface State {
  groups?: StoredGroup[];
  admissions: StoredAdmission[];
  records: Record<string, StoredRecord>;
  files: Record<string, { name: string; type: string; base64: string }>;
  /** Vínculos criados pela admissão (candidato e, depois de concluir, colaborador). */
  admittedMembers: MemberResponse[];
}

const KEY = 'arktall.mock.admissions.v1';
const now = () => new Date().toISOString();
const uid = (p: string) => `${p}-${Math.random().toString(36).slice(2, 10)}`;
const plusDays = (days: number) => {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
};

// ---------- estado ----------

// Inicializado no fim do módulo, depois de todas as constantes que o seed usa (evita a zona morta do `const`).
let state: State;

function storage(): Storage | null {
  try {
    return typeof localStorage === 'undefined' ? null : localStorage;
  } catch {
    return null;
  }
}

function load(): State {
  const raw = storage()?.getItem(KEY);
  const loaded: State = raw ? (JSON.parse(raw) as State) : seed();
  loaded.admittedMembers.forEach(attachMember);
  return loaded;
}

function save() {
  storage()?.setItem(KEY, JSON.stringify(state));
}

/** Vincula o membro criado pela admissão à lista de membros do mock (a mesma que /api/me e Pessoas usam). */
function attachMember(m: MemberResponse) {
  const i = members.findIndex((x) => x.membership.id === m.membership.id);
  if (i >= 0) members[i] = m;
  else members.push(m);
}

/** Chave do estado no localStorage (main.tsx escuta mudanças feitas por outra aba). */
export const STORAGE_KEY = KEY;

/** Outra aba gravou o estado: relê para as duas abas verem a mesma admissão. */
export function reloadFromStorage() {
  state = load();
}

/** Só para testes: volta ao estado inicial. */
export function resetMockAdmissions() {
  state.admittedMembers.forEach((m) => {
    const i = members.findIndex((x) => x.membership.id === m.membership.id);
    if (i >= 0) members.splice(i, 1);
  });
  storage()?.removeItem(KEY);
  state = seed();
  state.admittedMembers.forEach(attachMember);
}

function seed(): State {
  const s: State = { admissions: [], records: {}, files: {}, admittedMembers: [] };
  // Carla: aceitou o convite, preencheu e enviou; RH revisando; começa em 3 dias com contrato ainda por gerar.
  const carla = candidate('p-carla', 'Carla Mendes', 'carla.mendes@gmail.com');
  s.admittedMembers.push(carla);
  const a = newAdmission({
    companyId: 'company-arktall',
    inviteeName: 'Carla Mendes',
    inviteeEmail: 'carla.mendes@gmail.com',
    role: 'MEMBER',
    employmentType: 'CLT_TRIAL',
    jobTitle: 'Desenvolvedora backend',
    salaryAmount: 7800,
    weeklyHours: 40,
    contractValue: null,
    startDate: plusDays(3),
    endDate: plusDays(92),
    departmentId: 'd-plat',
    managerMembershipId: 'm-pedro',
    firstDayNotes: 'Chegar às 9h na recepção do 4º andar e procurar o Pedro.',
  }, 'Marina Costa');
  a.membershipId = carla.membership.id;
  a.invite!.usedAt = now();
  a.status = 'IN_REVIEW';
  a.submittedAt = now();
  for (const item of a.items) {
    const req = byCode(item.code);
    if (req.kind === 'GENERATED_DOCUMENT' || (!item.required && req.kind !== 'FILE')) continue;
    if (!item.required) continue;
    item.status = ['ID_DOCUMENT', 'PERSONAL_DATA'].includes(item.code) ? 'APPROVED' : 'SUBMITTED';
    item.submittedAt = now();
    if (req.kind === 'ACKNOWLEDGEMENT') item.acknowledgedAt = now();
    if (req.kind === 'FILE') addFile(s, a, item, `${item.code.toLowerCase()}.pdf`, 'application/pdf', 'UPLOADED');
  }
  s.records[carla.membership.id] = {
    personal: { fullName: 'Carla Mendes', birthDate: '1996-02-20', cpf: '52998224725', postalCode: '01310100', street: 'Av. Paulista', number: '1500', district: 'Bela Vista', city: 'São Paulo', state: 'SP', phone: '11988887777' },
    sensitive: { raceColor: 'WHITE', hasDisability: false, disabilityType: null },
    bankAccount: { bankCode: '341', branch: '0001', accountNumber: '99887-1', accountType: 'CHECKING', pixKey: null },
    dependents: [],
    noDependents: true,
    transportVoucherOptIn: false,
  };
  a.timeline.push(entry('ACCEPT_INVITE', 'Carla Mendes'), entry('SUBMIT', 'Carla Mendes'));
  s.admissions.push(a);

  // Daniel: convite enviado, ainda não aceitou.
  s.admissions.push(newAdmission({
    companyId: 'company-arktall',
    inviteeName: 'Daniel Prado',
    inviteeEmail: 'daniel.prado@outlook.com',
    role: 'MEMBER',
    employmentType: 'CONTRACTOR',
    jobTitle: 'Designer de produto',
    salaryAmount: null,
    weeklyHours: null,
    contractValue: 9500,
    startDate: plusDays(12),
    endDate: null,
    departmentId: 'd-com',
    managerMembershipId: null,
    firstDayNotes: null,
  }, 'Marina Costa'));
  return s;
}

function candidate(personId: string, name: string, email: string, companyId = 'company-arktall'): MemberResponse {
  return {
    name,
    email,
    membership: {
      id: uid('m'),
      personId,
      companyId,
      type: 'CANDIDATE',
      role: null,
      departmentId: null,
      jobTitle: null,
      startDate: null,
      endDate: null,
    },
  };
}

function entry(action: string, actorName: string | null, details: Record<string, unknown> = {}): TimelineEntry {
  return { action, at: now(), actorName, details };
}

type StartData = Omit<StartAdmissionRequest, 'role'> & { companyId: string; role: MembershipRole };

function newAdmission(d: StartData, actorName: string): StoredAdmission {
  const created = now();
  return {
    id: uid('adm'),
    companyId: d.companyId,
    membershipId: null,
    inviteeName: d.inviteeName.trim(),
    inviteeEmail: d.inviteeEmail.trim(),
    status: 'AWAITING_ADMITTEE',
    role: d.role,
    employmentType: d.employmentType,
    jobTitle: d.jobTitle,
    departmentId: d.departmentId,
    managerMembershipId: d.managerMembershipId,
    startDate: d.startDate,
    endDate: d.endDate,
    salaryAmount: d.salaryAmount,
    weeklyHours: d.weeklyHours,
    contractValue: d.contractValue,
    firstDayNotes: d.firstDayNotes,
    createdAt: created,
    submittedAt: null,
    exportedAt: null,
    concludedAt: null,
    cancelledAt: null,
    cancelReason: null,
    jobPositionId: d.jobPositionId ?? null,
    jobLevel: d.jobLevel ?? null,
    // Só as etapas ativas do combo geram itens (DEC-RH-100): ex. ASO no estágio quando a empresa liga o exame.
    items: comboFor(d.companyId, d.employmentType).requirements.map((req) => ({
      id: uid('item'),
      code: req.code,
      required: req.required,
      status: 'PENDING',
      returnComment: null,
      waiveReason: null,
      submittedAt: null,
      reviewedAt: null,
      acknowledgedAt: null,
    })),
    documents: [],
    timeline: [entry('CREATE', actorName), entry('INVITE', actorName)],
    invite: { token: token(), createdAt: created, expiresAt: new Date(Date.now() + 14 * 86_400_000).toISOString(), usedAt: null, revoked: false },
  };
}

function token() {
  const bytes = new Uint8Array(24);
  (globalThis.crypto ?? { getRandomValues: (b: Uint8Array) => b.map(() => Math.floor(Math.random() * 256)) }).getRandomValues(bytes);
  return Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
}

/**
 * PDF de demonstração válido (uma página A4 com título e linhas), para a visualização de documentos do RH abrir algo de
 * verdade no modo simulado. Texto em Latin-1 (WinAnsiEncoding), por isso acentos funcionam e btoa aceita a string.
 */
export function samplePdf(title: string, lines: string[]): string {
  const esc = (t: string) => t.replace(/[\\()]/g, (c) => `\\${c}`);
  const content = [
    '0.75 G 1 w 40 40 515 762 re S',
    `BT /F1 18 Tf 60 770 Td (${esc(title)}) Tj ET`,
    `BT /F2 11 Tf 60 740 Td 16 TL ${lines.map((l) => `(${esc(l)}) '`).join(' ')} ET`,
  ].join('\n');
  const objects = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>',
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>',
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>',
    `<< /Length ${content.length} >>\nstream\n${content}\nendstream`,
  ];
  let pdf = '%PDF-1.4\n';
  const offsets = objects.map((body, i) => {
    const at = pdf.length;
    pdf += `${i + 1} 0 obj\n${body}\nendobj\n`;
    return at;
  });
  const xref = pdf.length;
  pdf += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n${offsets.map((o) => `${String(o).padStart(10, '0')} 00000 n \n`).join('')}`;
  pdf += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF\n`;
  return pdf;
}

const demoPdf = (a: StoredAdmission, item: StoredItem, origin: 'GENERATED' | 'UPLOADED') =>
  btoa(
    samplePdf(byCode(item.code).label, [
      origin === 'GENERATED' ? 'Gerado pelo Arktall a partir da ficha.' : 'Enviado pelo admitido.',
      `Pessoa: ${a.inviteeName}`,
      `Cargo: ${a.jobTitle ?? '-'}`,
      '',
      'Documento simulado: dados de demonstração, sem valor legal.',
    ]),
  );

function addFile(s: State, a: StoredAdmission, item: StoredItem, name: string, type: string, origin: 'GENERATED' | 'UPLOADED', base64?: string) {
  const fileId = uid('file');
  const data = base64 ?? demoPdf(a, item, origin);
  s.files[fileId] = { name, type, base64: data };
  const previous = [...a.documents].reverse().find((d) => d.itemId === item.id && !d.superseded);
  if (previous) previous.superseded = true;
  const doc: StoredDoc = {
    id: uid('doc'),
    itemId: item.id,
    documentTypeCode: item.code,
    origin,
    fileId,
    fileName: name,
    contentType: type,
    sizeBytes: Math.round((data.length * 3) / 4),
    templateVersion: origin === 'GENERATED' ? 1 : null,
    supersedesDocumentId: previous?.id ?? null,
    superseded: false,
    createdAt: now(),
  };
  a.documents.push(doc);
  return doc;
}

// ---------- quem é quem ----------

export interface Viewer {
  personId: string;
  name: string;
  membership: MemberResponse['membership'];
}

export function viewerIn(companyId: string, personId: string): Viewer | null {
  const m = members.find((x) => x.membership.personId === personId && x.membership.companyId === companyId && x.membership.endDate === null);
  return m ? { personId, name: m.name, membership: m.membership } : null;
}

const isHr = (v: Viewer) => v.membership.role === 'HR' || v.membership.role === 'ADMIN';

function managedDepartments(v: Viewer) {
  if (v.membership.role !== 'MANAGER') return new Set<string>();
  return new Set(departmentManagers.filter((d) => d.membershipId === v.membership.id).map((d) => d.departmentId));
}

function visible(companyId: string, v: Viewer) {
  const all = state.admissions.filter((a) => a.companyId === companyId);
  if (isHr(v)) return all;
  const deps = managedDepartments(v);
  return all.filter((a) => a.departmentId !== null && deps.has(a.departmentId));
}

const notFound = () => new MockError(404, 'Admissão não encontrada.');
const forbidden = () => new MockError(403, 'Você não tem autorização para agir nessa empresa.');

function requireEmployee(v: Viewer | null, roles?: MembershipRole[]): Viewer {
  if (!v || v.membership.type !== 'EMPLOYEE' || !v.membership.role) throw forbidden();
  if (roles && !roles.includes(v.membership.role)) throw forbidden();
  return v;
}

function forHr(companyId: string, v: Viewer | null, id: string) {
  requireEmployee(v, ['HR', 'ADMIN']);
  const a = state.admissions.find((x) => x.id === id && x.companyId === companyId);
  if (!a) throw notFound();
  return a;
}

function forAdmittee(companyId: string, v: Viewer | null) {
  if (!v) throw forbidden();
  const a = [...state.admissions].reverse().find((x) => x.companyId === companyId && x.membershipId === v.membership.id);
  if (!a) throw notFound();
  return a;
}

const item = (a: StoredAdmission, itemId: string) => {
  const i = a.items.find((x) => x.id === itemId);
  if (!i) throw notFound();
  return i;
};

// ---------- máquina de estados (cópia da AdmissionStateMachine) ----------

type Action = 'SUBMIT' | 'RETURN_ITEM' | 'EXPORT' | 'REOPEN' | 'CONCLUDE' | 'CANCEL';

export function next(s: AdmissionStatus, action: Action): AdmissionStatus {
  const t: AdmissionStatus | null = {
    SUBMIT: s === 'AWAITING_ADMITTEE' || s === 'RETURNED' ? 'IN_REVIEW' : null,
    RETURN_ITEM: s === 'IN_REVIEW' || s === 'RETURNED' ? 'RETURNED' : null,
    EXPORT: s === 'IN_REVIEW' || s === 'WITH_ACCOUNTANT' ? 'WITH_ACCOUNTANT' : null,
    REOPEN: s === 'WITH_ACCOUNTANT' ? 'IN_REVIEW' : null,
    CONCLUDE: s === 'IN_REVIEW' || s === 'WITH_ACCOUNTANT' ? 'CONCLUDED' : null,
    CANCEL: s === 'CONCLUDED' || s === 'CANCELLED' ? null : 'CANCELLED',
  }[action] as AdmissionStatus | null;
  if (!t) throw new MockError(409, 'Essa ação não vale nesta etapa da admissão.');
  return t;
}

const admitteeCanEdit = (s: AdmissionStatus) => s === 'AWAITING_ADMITTEE' || s === 'RETURNED';
// O RH confere cada item quando ele chega (DEC-RH-91).
const canReview = (s: AdmissionStatus) => s === 'AWAITING_ADMITTEE' || s === 'IN_REVIEW' || s === 'RETURNED';
const canGenerate = (s: AdmissionStatus) => s === 'AWAITING_ADMITTEE' || s === 'IN_REVIEW' || s === 'RETURNED';

function submitItem(i: StoredItem, by: 'ADMITTEE' | 'HR' = 'ADMITTEE') {
  if (i.status === 'APPROVED' || i.status === 'WAIVED') {
    throw new MockError(409, i.status === 'APPROVED' ? 'Esse item já foi aprovado pelo RH.' : 'Esse item foi dispensado pelo RH.');
  }
  i.status = 'SUBMITTED';
  i.submittedAt = now();
  i.submittedBy = by;
  i.returnDraft = null;
}

// ---------- visões ----------

/** Documento como a API devolve (sem o campo interno itemId). */
function publicDoc(d: StoredDoc): AdmissionDocument {
  const copy: Partial<StoredDoc> = { ...d };
  delete copy.itemId;
  return copy as AdmissionDocument;
}

function progress(items: StoredItem[]): Progress {
  const req = items.filter((i) => i.required);
  const resolved = req.filter((i) => i.status === 'APPROVED' || i.status === 'WAIVED').length;
  return {
    resolved,
    total: req.length,
    awaitingReview: items.filter((i) => i.status === 'SUBMITTED').length,
    returned: items.filter((i) => i.status === 'RETURNED').length,
    pending: req.length - resolved,
  };
}

function summary(a: StoredAdmission): AdmissionSummary {
  const p = progress(a.items);
  const soon = new Date(`${a.startDate}T00:00:00`).getTime() <= Date.now() + 7 * 86_400_000;
  return {
    id: a.id,
    inviteeName: a.inviteeName,
    jobTitle: a.jobTitle,
    employmentType: a.employmentType,
    departmentId: a.departmentId,
    startDate: a.startDate,
    status: a.status,
    progress: p,
    startsSoonWithPending: a.status !== 'CONCLUDED' && a.status !== 'CANCELLED' && p.pending > 0 && soon,
    groupId: a.groupId ?? null,
  };
}

function detail(a: StoredAdmission, audience: Audience): AdmissionDetail {
  const hr = audience === 'HR';
  const manager = audience === 'MANAGER';
  const sections = SECTION_ORDER.map((section) => ({
    section,
    items: a.items
      .filter((i) => byCode(i.code).section === section)
      .map((i): AdmissionItem => {
        const req = byCode(i.code);
        return {
          id: i.id,
          code: i.code,
          label: req.label,
          helpText: req.helpText,
          kind: req.kind,
          formCode: req.formCode,
          required: i.required,
          status: i.status,
          returnComment: manager ? null : i.returnComment,
          waiveReason: hr ? i.waiveReason : null,
          submittedAt: i.submittedAt,
          reviewedAt: i.reviewedAt,
          acknowledgedAt: i.acknowledgedAt,
          documents: manager ? [] : a.documents.filter((d) => d.itemId === i.id).map(publicDoc),
          returnDraft: hr ? (i.returnDraft ?? null) : null,
          submittedBy: i.submittedBy ?? null,
          awaitingSignature: awaitingSignature(a, i),
        };
      }),
  })).filter((s) => s.items.length > 0);
  return {
    id: a.id,
    inviteeName: a.inviteeName,
    inviteeEmail: hr ? a.inviteeEmail : null,
    status: a.status,
    role: a.role,
    employmentType: a.employmentType,
    jobTitle: a.jobTitle,
    departmentId: a.departmentId,
    managerMembershipId: a.managerMembershipId,
    startDate: a.startDate,
    endDate: a.endDate,
    salaryAmount: manager ? null : a.salaryAmount,
    weeklyHours: a.weeklyHours,
    contractValue: manager ? null : a.contractValue,
    firstDayNotes: a.firstDayNotes,
    createdAt: a.createdAt,
    submittedAt: a.submittedAt,
    exportedAt: a.exportedAt,
    concludedAt: a.concludedAt,
    cancelledAt: a.cancelledAt,
    cancelReason: hr || audience === 'ADMITTEE' ? a.cancelReason : null,
    inviteAccepted: a.membershipId !== null,
    progress: progress(a.items),
    sections,
    invite:
      hr && a.invite
        ? {
            state: a.invite.usedAt ? 'USED' : a.invite.revoked ? 'REVOKED' : new Date(a.invite.expiresAt).getTime() < Date.now() ? 'EXPIRED' : 'VALID',
            createdAt: a.invite.createdAt,
            expiresAt: a.invite.expiresAt,
            usedAt: a.invite.usedAt,
          }
        : null,
    timeline: hr ? a.timeline : [],
    journey: calculateJourney({
      status: a.status,
      employmentType: a.employmentType,
      startDate: a.startDate,
      inviteAccepted: a.membershipId !== null,
      items: a.items.map((i) => ({ section: byCode(i.code).section, kind: byCode(i.code).kind, required: i.required, status: i.status, awaitingSignature: awaitingSignature(a, i) })),
      rules: stepRules(a.employmentType),
      registrationReceived: a.registration?.status === 'DONE',
      today: new Date().toISOString().slice(0, 10),
    }),
    jobPositionId: a.jobPositionId ?? null,
    jobLevel: a.jobLevel ?? null,
    groupId: a.groupId ?? null,
    exam: a.exam ? { ...a.exam, result: manager ? null : a.exam.result, notes: hr ? a.exam.notes : null } : null,
    registration: hr ? registrationView(a) : null,
  };
}

const commit = <T>(value: T): T => {
  save();
  return value;
};

// ---------- RH / gestor ----------

export function listAdmissions(companyId: string, v: Viewer | null, status?: string | null) {
  const viewer = requireEmployee(v, ['HR', 'ADMIN', 'MANAGER']);
  return visible(companyId, viewer)
    .filter((a) => !status || a.status === status)
    .sort((x, y) => x.startDate.localeCompare(y.startDate))
    .map(summary);
}

export function getAdmission(companyId: string, v: Viewer | null, id: string) {
  const viewer = requireEmployee(v, ['HR', 'ADMIN', 'MANAGER']);
  const a = visible(companyId, viewer).find((x) => x.id === id);
  if (!a) throw notFound();
  return detail(a, isHr(viewer) ? 'HR' : 'MANAGER');
}

export function startAdmission(companyId: string, v: Viewer | null, body: StartAdmissionRequest, origin: string) {
  const hr = requireEmployee(v, ['HR', 'ADMIN']);
  const email = body.inviteeEmail.trim().toLowerCase();
  if (!body.inviteeName?.trim() || !email.includes('@')) throw new MockError(400, 'Confira: nome e e-mail.');
  if (body.employmentType !== 'CLT' && body.employmentType !== 'CONTRACTOR' && !body.endDate) {
    throw new MockError(422, 'Esse tipo de contrato exige a data de fim combinada.');
  }
  if (body.employmentType === 'CONTRACTOR' && body.salaryAmount != null) {
    throw new MockError(422, 'Contrato PJ não tem salário; informe o valor do contrato.');
  }
  if (body.role === 'ADMIN' && hr.membership.role !== 'ADMIN') {
    throw new MockError(422, 'Só um administrador pode admitir alguém como administrador.');
  }
  if (members.some((m) => m.membership.companyId === companyId && m.membership.type === 'EMPLOYEE' && m.membership.endDate === null && m.email.toLowerCase() === email)) {
    throw new MockError(422, 'Essa pessoa já faz parte da equipe. Para mudar o contrato, use a troca de contrato.');
  }
  if (state.admissions.some((a) => a.companyId === companyId && a.status !== 'CONCLUDED' && a.status !== 'CANCELLED' && a.inviteeEmail.toLowerCase() === email)) {
    throw new MockError(422, 'Já existe uma admissão em andamento para esse e-mail.');
  }
  if (!comboFor(companyId, body.employmentType).enabled) {
    throw new MockError(422, 'Este tipo de contrato não está ligado na empresa. Ligue o combo em Configurações do RH.');
  }
  const position = body.jobPositionId ? positionIn(companyId, body.jobPositionId) : null;
  const a = newAdmission({ ...body, jobTitle: position?.name ?? body.jobTitle, companyId, role: body.role ?? 'MEMBER' }, hr.name);
  state.admissions.push(a);
  return commit({ admission: detail(a, 'HR'), inviteLink: `${origin}/convite/${a.invite!.token}`, inviteExpiresAt: a.invite!.expiresAt });
}

/** Turma (DEC-RH-101): tudo ou nada, como a transação do AdmissionService.startGroup. */
export function startGroup(companyId: string, v: Viewer | null, body: StartGroupRequest, origin: string): GroupStartedResponse {
  requireEmployee(v, ['HR', 'ADMIN']);
  if (!body.name?.trim()) throw new MockError(422, 'Dê um nome à turma.');
  if (!body.people || body.people.length < 2) {
    throw new MockError(422, 'Uma turma tem ao menos duas pessoas; para uma só, use a admissão comum.');
  }
  if (new Set(body.people.map((p) => p.email.trim().toLowerCase())).size < body.people.length) {
    throw new MockError(422, 'Há e-mails repetidos na turma.');
  }
  const snapshot = JSON.stringify(state);
  try {
    const group: StoredGroup = { id: uid('grp'), companyId, name: body.name.trim(), employmentType: body.terms.employmentType, startDate: body.terms.startDate };
    const admissions = body.people.map((p) => {
      const started = startAdmission(companyId, v, { ...body.terms, inviteeName: p.name, inviteeEmail: p.email, startDate: p.startDate || body.terms.startDate }, origin);
      const stored = state.admissions.find((a) => a.id === started.admission.id)!;
      stored.groupId = group.id;
      return { ...started, admission: { ...started.admission, groupId: group.id } };
    });
    state.groups = [...(state.groups ?? []), group];
    return commit({ id: group.id, name: group.name, admissions });
  } catch (e) {
    state = JSON.parse(snapshot) as State;
    save();
    throw e;
  }
}

export function getGroup(companyId: string, v: Viewer | null, groupId: string): GroupResponse {
  const viewerOk = requireEmployee(v, ['HR', 'ADMIN', 'MANAGER']);
  const group = state.groups?.find((g) => g.id === groupId && g.companyId === companyId);
  if (!group) throw new MockError(404, 'Admissão não encontrada.');
  const admissions = listAdmissions(companyId, viewerOk).filter((a) => a.groupId === groupId);
  return { id: group.id, name: group.name, employmentType: group.employmentType, startDate: group.startDate, admissions };
}

export function reissueInvite(companyId: string, v: Viewer | null, id: string, origin: string) {
  const a = forHr(companyId, v, id);
  if (a.membershipId || a.status === 'CONCLUDED' || a.status === 'CANCELLED') {
    throw new MockError(422, 'O convite já foi aceito ou a admissão foi encerrada.');
  }
  a.invite = { token: token(), createdAt: now(), expiresAt: new Date(Date.now() + 14 * 86_400_000).toISOString(), usedAt: null, revoked: false };
  a.timeline.push(entry('INVITE', v!.name, { reissued: true }));
  return commit({ admission: detail(a, 'HR'), inviteLink: `${origin}/convite/${a.invite.token}`, inviteExpiresAt: a.invite.expiresAt });
}

export function reviewItem(companyId: string, v: Viewer | null, id: string, itemId: string, kind: 'approve' | 'return' | 'waive', text?: string) {
  const a = forHr(companyId, v, id);
  if (!canReview(a.status)) throw new MockError(409, 'A admissão não está em revisão.');
  const i = item(a, itemId);
  if (kind !== 'approve' && !text?.trim()) {
    throw new MockError(400, kind === 'return' ? 'Escreva o que precisa ser corrigido.' : 'Informe o motivo da dispensa.');
  }
  if (kind === 'approve') requireApprovable(a, i);
  i.returnDraft = null;
  if (kind === 'approve') {
    if (i.status !== 'SUBMITTED') throw new MockError(409, 'Só um item enviado pode ser aprovado.');
    i.status = 'APPROVED';
  } else if (kind === 'return') {
    if (i.status !== 'SUBMITTED' && i.status !== 'APPROVED') throw new MockError(409, 'Só um item enviado ou aprovado pode ser devolvido.');
    i.status = 'RETURNED';
    i.returnComment = text!.trim();
    if (a.status !== 'AWAITING_ADMITTEE') a.status = next(a.status, 'RETURN_ITEM');
  } else {
    if (i.status === 'APPROVED' || i.status === 'WAIVED') throw new MockError(409, 'Esse item já está resolvido.');
    i.status = 'WAIVED';
    i.waiveReason = text!.trim();
  }
  i.reviewedAt = now();
  a.timeline.push(entry({ approve: 'APPROVE', return: 'RETURN', waive: 'WAIVE' }[kind], v!.name, { requirement: i.code, ...(text ? { comment: text } : {}) }));
  return commit(detail(a, 'HR'));
}

export function generateDocuments(companyId: string, v: Viewer | null, id: string, body: { itemIds?: string[]; equipmentDescription?: string }) {
  const a = forHr(companyId, v, id);
  if (!canGenerate(a.status)) throw new MockError(409, 'Não dá para gerar documentos nesta etapa da admissão.');
  if (!a.membershipId) throw new MockError(422, 'O admitido ainda não aceitou o convite.');
  const rec = state.records[a.membershipId];
  if (!rec?.personal?.fullName || !rec.personal.cpf) throw new MockError(422, 'O admitido ainda não preencheu "Seus dados".');
  const explicit = !!body.itemIds?.length;
  for (const i of a.items) {
    const req = byCode(i.code);
    if (!req.templateCode || (explicit && !body.itemIds!.includes(i.id))) continue;
    const has = a.documents.some((d) => d.itemId === i.id);
    if (!explicit && has && !(i.status === 'RETURNED' && req.kind === 'GENERATED_DOCUMENT')) continue;
    if (explicit && (i.status === 'APPROVED' || i.status === 'WAIVED')) {
      throw new MockError(422, `"${req.label}" já foi aprovado ou dispensado; devolva o item antes de gerar de novo.`);
    }
    if (req.templateCode === 'EQUIPMENT_TERM' && !body.equipmentDescription?.trim()) {
      if (explicit) throw new MockError(422, 'Descreva o equipamento para gerar o termo.');
      continue;
    }
    addFile(state, a, i, `${req.label} - ${rec.personal.fullName}.pdf`, 'application/pdf', 'GENERATED');
    if (req.kind === 'GENERATED_DOCUMENT') submitItem(i);
    a.timeline.push(entry('GENERATE_DOCUMENT', v!.name, { template: req.templateCode, templateVersion: 1 }));
  }
  return commit(detail(a, 'HR'));
}

/** O RH anexa no item (DEC-RH-102): documento que chegou por fora (FILE) ou a versão assinada de um gerado. */
export function uploadSigned(companyId: string, v: Viewer | null, id: string, itemId: string, name: string, type: string, base64: string) {
  const a = forHr(companyId, v, id);
  if (!canGenerate(a.status)) throw new MockError(409, 'Não dá para anexar documentos nesta etapa da admissão.');
  const i = item(a, itemId);
  const kind = byCode(i.code).kind;
  if (kind === 'GENERATED_DOCUMENT') {
    if (!a.documents.some((d) => d.itemId === i.id)) throw new MockError(422, 'Gere o documento antes de anexar a versão assinada.');
  } else if (kind !== 'FILE') {
    throw new MockError(422, 'Esse item não recebe arquivo.');
  }
  if (!a.membershipId) throw new MockError(422, 'O admitido ainda não aceitou o convite.');
  checkFile(name, type, base64);
  submitItem(i, 'HR');
  addFile(state, a, i, name, type, 'UPLOADED', base64);
  a.timeline.push(entry('UPLOAD_FILE', v!.name, { requirement: i.code, by: 'HR' }));
  return commit(detail(a, 'HR'));
}

// ---------- devolução em lote (DEC-RH-91, DEC-RH-110), como o AdmissionReturnService ----------

function reviewable(companyId: string, v: Viewer | null, id: string) {
  const a = forHr(companyId, v, id);
  if (!canReview(a.status)) throw new MockError(409, 'A admissão não está em conferência.');
  return a;
}

export function markReturn(companyId: string, v: Viewer | null, id: string, itemId: string, text?: string) {
  if (!text?.trim()) throw new MockError(422, 'Escreva o que precisa ser corrigido.');
  const a = reviewable(companyId, v, id);
  const i = item(a, itemId);
  if (i.status !== 'SUBMITTED' && i.status !== 'APPROVED') throw new MockError(409, 'Só um item enviado ou aprovado pode ser marcado para devolver.');
  i.returnDraft = text.trim();
  return commit(detail(a, 'HR'));
}

export function unmarkReturn(companyId: string, v: Viewer | null, id: string, itemId: string) {
  const a = reviewable(companyId, v, id);
  item(a, itemId).returnDraft = null;
  return commit(detail(a, 'HR'));
}

export function sendReturnBatch(companyId: string, v: Viewer | null, id: string) {
  const a = reviewable(companyId, v, id);
  const marked = a.items.filter((i) => i.returnDraft);
  if (!marked.length) throw new MockError(422, 'Nenhum item marcado para devolver.');
  for (const i of marked) {
    i.status = 'RETURNED';
    i.returnComment = i.returnDraft!;
    i.returnDraft = null;
    i.reviewedAt = now();
  }
  if (a.status !== 'AWAITING_ADMITTEE') a.status = next(a.status, 'RETURN_ITEM');
  a.timeline.push(entry('RETURN_BATCH', v!.name, { items: marked.length }));
  return commit(detail(a, 'HR'));
}

/** Mesmo texto do AdmissionReturnService.render: sem o motivo nem o documento (DEC-RH-89). */
export function returnMessage(companyId: string, v: Viewer | null, id: string, origin: string) {
  const a = forHr(companyId, v, id);
  const count = a.items.filter((i) => i.status === 'RETURNED').length;
  if (!count) throw new MockError(422, 'Não há itens devolvidos para avisar.');
  const c = companies.find((x) => x.id === companyId);
  const company = c?.tradeName || c?.legalName || 'Empresa';
  const first = a.inviteeName.trim().split(/\s+/)[0];
  const subject = `${company}: ${count === 1 ? '1 item da sua admissão precisa de ajuste' : `${count} itens da sua admissão precisam de ajuste`}`;
  const body = count === 1
    ? 'O RH conferiu o que você enviou e 1 item precisa ser corrigido. Entre no Arktall para ver o que mudar e reenviar.'
    : `O RH conferiu o que você enviou e ${count} itens precisam ser corrigidos. Entre no Arktall para ver o que mudar em cada um e reenviar.`;
  const link = `${origin}/c/${companyId}/admissao`;
  const esc = (t: string) => t.replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]!);
  const brand = '#5b4bdb';
  const html = `<!DOCTYPE html><html lang="pt-BR"><body style="margin:0;padding:32px 12px;background:#f4f4f7;font-family:Arial,Helvetica,sans-serif;color:#1f2330;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:520px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;">
<tr><td style="background:${brand};padding:20px 28px;color:#fff;font-size:18px;font-weight:bold;">${esc(company)}</td></tr>
<tr><td style="padding:28px;"><p style="margin:0 0 12px;font-size:16px;">Olá, ${esc(first)}!</p><p style="margin:0 0 20px;font-size:15px;line-height:22px;">${esc(body)}</p>
<a href="${esc(link)}" style="display:inline-block;padding:12px 22px;background:${brand};border-radius:8px;color:#fff;font-weight:bold;text-decoration:none;">Ver o que corrigir</a>
<p style="margin:20px 0 0;font-size:12px;color:#6b7080;">Se o botão não abrir, copie este endereço no navegador:<br/>${esc(link)}</p></td></tr>
<tr><td style="padding:14px 28px;border-top:1px solid #ececf1;font-size:11px;color:#9a9eac;">feito com Arktall</td></tr></table></body></html>`;
  return { subject, html, text: `Olá, ${first}!\n\n${body}\n\n${link}\n\n${company}`, count };
}

// ---------- exame, assinaturas e registro (fatia 5), como o AdmissionStepService ----------

const ACTIVE: AdmissionStatus[] = ['AWAITING_ADMITTEE', 'IN_REVIEW', 'RETURNED'];
const asoItem = (a: StoredAdmission) => a.items.find((i) => byCode(i.code).section === 'HEALTH');
const latestDoc = (a: StoredAdmission, i: StoredItem) => [...a.documents].reverse().find((d) => d.itemId === i.id && !d.superseded);

function awaitingSignature(a: StoredAdmission, i: StoredItem) {
  if (byCode(i.code).kind !== 'GENERATED_DOCUMENT' || i.status !== 'SUBMITTED') return false;
  const doc = latestDoc(a, i);
  return !!doc && doc.origin === 'GENERATED' && i.acknowledgedDocumentId !== doc.id;
}

function requireCanSign(a: StoredAdmission) {
  const aso = asoItem(a);
  if (!aso || aso.status === 'WAIVED') return;
  if (a.exam?.result !== 'FIT') throw new MockError(422, 'O exame admissional precisa estar apto antes das assinaturas (NR-7).');
}

function requireApprovable(a: StoredAdmission, i: StoredItem) {
  const req = byCode(i.code);
  if (req.section === 'HEALTH' && a.exam?.result !== 'FIT') throw new MockError(422, 'Registre o resultado do exame (apto) para aprovar o ASO.');
  if (req.kind === 'GENERATED_DOCUMENT') {
    requireCanSign(a);
    if (awaitingSignature(a, i)) throw new MockError(422, 'A pessoa ainda não aceitou este documento. Peça o aceite dela no Arktall ou anexe a cópia assinada.');
  }
}

function activeForHr(companyId: string, v: Viewer | null, id: string) {
  const a = forHr(companyId, v, id);
  if (!ACTIVE.includes(a.status)) throw new MockError(409, 'O exame se registra antes do envio ao contador.');
  if (!asoItem(a)) throw new MockError(422, 'Este tipo de contrato não tem exame admissional nesta empresa.');
  return a;
}

export function scheduleExam(companyId: string, v: Viewer | null, id: string, body: { clinic?: string | null; scheduledAt?: string | null }) {
  const a = activeForHr(companyId, v, id);
  a.exam = { clinic: body.clinic?.trim() || null, scheduledAt: body.scheduledAt ?? null, result: a.exam?.result ?? null, notes: a.exam?.notes ?? null, resultAt: a.exam?.resultAt ?? null };
  a.timeline.push(entry('SCHEDULE_EXAM', v!.name, { clinic: a.exam.clinic }));
  return commit(detail(a, 'HR'));
}

export function examResult(companyId: string, v: Viewer | null, id: string, body: { result?: 'FIT' | 'UNFIT'; notes?: string | null }) {
  if (!body.result) throw new MockError(400, 'Informe o resultado: apto ou inapto.');
  const a = activeForHr(companyId, v, id);
  const aso = asoItem(a)!;
  if (aso.status !== 'SUBMITTED' && aso.status !== 'APPROVED') throw new MockError(422, 'Anexe o ASO (a pessoa ou o RH) antes de registrar o resultado.');
  a.exam = { clinic: a.exam?.clinic ?? null, scheduledAt: a.exam?.scheduledAt ?? null, result: body.result, notes: body.notes?.trim() || null, resultAt: now() };
  if (body.result === 'FIT' && aso.status === 'SUBMITTED') {
    aso.status = 'APPROVED';
    aso.reviewedAt = now();
  }
  a.timeline.push(entry('EXAM_RESULT', v!.name, { result: body.result }));
  return commit(detail(a, 'HR'));
}

export function sign(companyId: string, v: Viewer | null, itemId: string) {
  const a = forAdmittee(companyId, v);
  if (!ACTIVE.includes(a.status)) throw new MockError(409, 'A admissão não está aberta para assinaturas.');
  const i = item(a, itemId);
  if (byCode(i.code).kind !== 'GENERATED_DOCUMENT') throw new MockError(422, 'Esse item não é um documento para assinar.');
  const doc = latestDoc(a, i);
  if (!doc || doc.origin !== 'GENERATED') throw new MockError(422, 'O RH ainda não gerou esse documento.');
  requireCanSign(a);
  submitItem(i);
  i.acknowledgedAt = now();
  i.acknowledgedDocumentId = doc.id;
  a.timeline.push(entry('ACCEPT_DOCUMENT', v!.name, { requirement: i.code }));
  return commit(detail(a, 'ADMITTEE'));
}

function openRegistration(a: StoredAdmission) {
  const rules = stepRules(a.employmentType);
  if (!rules.registrationEvent || a.registration?.status === 'OPEN') return;
  let due: string | null = null;
  if (rules.registrationDueDaysBefore != null) {
    const d = new Date(`${a.startDate}T00:00:00Z`);
    d.setUTCDate(d.getUTCDate() - rules.registrationDueDaysBefore);
    due = d.toISOString().slice(0, 10);
  }
  a.registration = { taskId: uid('task'), status: 'OPEN', dueDate: due, receiptFileId: null, receivedAt: null };
}

function registrationView(a: StoredAdmission) {
  const event = stepRules(a.employmentType).registrationEvent;
  if (!event) return null;
  const r = a.registration;
  return { event, taskId: r?.taskId ?? null, status: r?.status ?? null, dueDate: r?.dueDate ?? null, receiptFileId: r?.receiptFileId ?? null, receivedAt: r?.receivedAt ?? null };
}

export function registrationReceipt(companyId: string, v: Viewer | null, id: string, name: string, type: string, base64: string) {
  const a = forHr(companyId, v, id);
  if (a.status !== 'WITH_ACCOUNTANT') throw new MockError(409, 'O recibo entra depois de enviar a admissão ao contador.');
  if (a.registration?.status !== 'OPEN') throw new MockError(422, 'Não há registro esperando recibo nesta admissão.');
  checkFile(name, type, base64);
  const fileId = uid('file');
  state.files[fileId] = { name, type, base64 };
  a.registration = { ...a.registration, status: 'DONE', receiptFileId: fileId, receivedAt: now() };
  a.timeline.push(entry('REGISTRATION_RECEIPT', v!.name, {}));
  return commit(detail(a, 'HR'));
}

function blocking(a: StoredAdmission) {
  return a.items.filter((i) => i.required && i.status !== 'APPROVED' && i.status !== 'WAIVED');
}

function requireResolved(a: StoredAdmission) {
  const pending = blocking(a);
  if (pending.length) {
    throw new MockError(422, `Itens obrigatórios ainda não aprovados nem dispensados: ${pending.map((i) => byCode(i.code).label).join(', ')}.`);
  }
}

export function exportPackage(companyId: string, v: Viewer | null, id: string, includeSensitive: boolean) {
  const a = forHr(companyId, v, id);
  next(a.status, 'EXPORT');
  requireResolved(a);
  const rec = state.records[a.membershipId!] ?? null;
  const files: { name: string; data: Uint8Array }[] = [];
  for (const i of a.items.filter((x) => x.status === 'APPROVED')) {
    const doc = [...a.documents].reverse().find((d) => d.itemId === i.id && !d.superseded);
    if (!doc) continue;
    files.push({ name: `documentos/${i.code.toLowerCase()}-${doc.fileName}`, data: fromBase64(state.files[doc.fileId].base64) });
  }
  const p = rec?.personal ?? {};
  const header = ['nome', 'cpf', 'nascimento', 'cidade', 'uf', 'tipo_contrato', 'cargo', 'inicio', 'salario', ...(includeSensitive ? ['raca_cor', 'pcd'] : [])];
  const row = [p.fullName, p.cpf, p.birthDate, p.city, p.state, a.employmentType, a.jobTitle, a.startDate, a.salaryAmount, ...(includeSensitive ? [rec?.sensitive?.raceColor, rec?.sensitive?.hasDisability] : [])];
  const csv = `\uFEFF${header.map((h) => `"${h}"`).join(';')}\r\n${row.map((x) => `"${x ?? ''}"`).join(';')}\r\n`;
  files.push({ name: 'ficha.csv', data: new TextEncoder().encode(csv) });
  files.push({ name: 'LEIA-ME.txt', data: new TextEncoder().encode(`Pacote de admissão simulado — ${a.inviteeName}\n`) });
  a.status = next(a.status, 'EXPORT');
  a.exportedAt = now();
  openRegistration(a);
  a.timeline.push(entry('EXPORT', v!.name, { documents: files.length - 2, includeSensitive }));
  save();
  return { fileName: `admissao-${slug(a.inviteeName)}.zip`, data: makeZip(files) };
}

export function reopen(companyId: string, v: Viewer | null, id: string, text?: string) {
  const a = forHr(companyId, v, id);
  a.status = next(a.status, 'REOPEN');
  if (a.registration?.status === 'OPEN') a.registration.status = 'CANCELLED';
  a.timeline.push(entry('REOPEN', v!.name, text ? { reason: text } : {}));
  return commit(detail(a, 'HR'));
}

export function conclude(companyId: string, v: Viewer | null, id: string) {
  const a = forHr(companyId, v, id);
  next(a.status, 'CONCLUDE');
  requireResolved(a);
  if (stepRules(a.employmentType).registrationEvent && a.registration?.status !== 'DONE') {
    throw new MockError(422, 'Anexe o recibo do registro no eSocial antes de concluir.');
  }
  const m = state.admittedMembers.find((x) => x.membership.id === a.membershipId);
  if (!m) throw new MockError(422, 'O admitido ainda não aceitou o convite.');
  m.membership = { ...m.membership, type: 'EMPLOYEE', role: a.role, departmentId: a.departmentId, jobTitle: a.jobTitle, startDate: a.startDate };
  attachMember(m);
  a.status = 'CONCLUDED';
  a.concludedAt = now();
  a.timeline.push(entry('CONCLUDE', v!.name));
  return commit(detail(a, 'HR'));
}

export function cancel(companyId: string, v: Viewer | null, id: string, text: string) {
  if (!text?.trim()) throw new MockError(400, 'Informe o motivo do cancelamento.');
  const a = forHr(companyId, v, id);
  a.status = next(a.status, 'CANCEL');
  a.cancelledAt = now();
  a.cancelReason = text.trim();
  if (a.invite && !a.invite.usedAt) a.invite.revoked = true;
  const m = state.admittedMembers.find((x) => x.membership.id === a.membershipId);
  if (m && m.membership.type === 'CANDIDATE') {
    m.membership = { ...m.membership, endDate: new Date().toISOString().slice(0, 10) };
    attachMember(m);
  }
  a.timeline.push(entry('CANCEL', v!.name, { reason: text.trim() }));
  return commit(detail(a, 'HR'));
}

export function recordForHr(companyId: string, v: Viewer | null, id: string, full: boolean): RecordView {
  const a = forHr(companyId, v, id);
  const rec = a.membershipId ? state.records[a.membershipId] : undefined;
  if (full) {
    a.timeline.push(entry('VIEW_SENSITIVE', v!.name));
    save();
  }
  return view(rec, !full);
}

export function home(companyId: string, v: Viewer | null): AdmissionHome {
  const viewer = requireEmployee(v);
  const empty: AdmissionHome = { awaitingReview: 0, awaitingAdmittee: 0, startingSoon: [], arrivingInMyTeam: [] };
  if (viewer.membership.role === 'MEMBER') return empty;
  const list = visible(companyId, viewer);
  const today = new Date().toISOString().slice(0, 10);
  const inDays = (d: number) => plusDays(d);
  if (isHr(viewer)) {
    return {
      ...empty,
      awaitingReview: list.filter((a) => a.status === 'IN_REVIEW').length,
      awaitingAdmittee: list.filter((a) => a.status === 'AWAITING_ADMITTEE' || a.status === 'RETURNED').length,
      startingSoon: list
        .filter((a) => a.status !== 'CONCLUDED' && a.status !== 'CANCELLED' && progress(a.items).pending > 0 && a.startDate >= today && a.startDate <= inDays(7))
        .map((a) => ({ admissionId: a.id, name: a.inviteeName, startDate: a.startDate, pendingItems: progress(a.items).pending, status: a.status })),
    };
  }
  return {
    ...empty,
    arrivingInMyTeam: list
      .filter((a) => a.status !== 'CANCELLED' && a.startDate >= today && a.startDate <= inDays(14))
      .map((a) => ({ admissionId: a.id, name: a.inviteeName, jobTitle: a.jobTitle, startDate: a.startDate, departmentId: a.departmentId, ready: a.status === 'CONCLUDED' })),
  };
}

// ---------- convite ----------

function inviteByToken(tk: string) {
  const a = state.admissions.find((x) => x.invite?.token === tk);
  if (!a || !a.invite || a.invite.usedAt || a.invite.revoked || new Date(a.invite.expiresAt).getTime() < Date.now()) {
    throw new MockError(404, 'Este convite não é válido. Peça um link novo a quem convidou você.');
  }
  return a;
}

/** Só para o modo simulado: nome e e-mail completos do convidado, para criar a conta simulada dele. */
export function inviteeOf(tk: string) {
  const a = inviteByToken(tk);
  return { name: a.inviteeName, email: a.inviteeEmail };
}

export function previewInvite(tk: string): InvitePreview {
  const a = inviteByToken(tk);
  const c = companies.find((x) => x.id === a.companyId)!;
  const [user, domain] = a.inviteeEmail.split('@');
  return { companyName: c.tradeName ?? c.legalName, inviteeName: a.inviteeName, maskedEmail: `${user[0]}***@${domain}`, purpose: 'ADMISSION', expiresAt: a.invite!.expiresAt };
}

export function acceptInvite(tk: string, person: { personId: string; name: string; email: string }) {
  const a = inviteByToken(tk);
  if (person.email.toLowerCase() !== a.inviteeEmail.toLowerCase()) {
    throw new MockError(403, 'Este convite foi enviado para outro e-mail. Entre com a conta desse e-mail.');
  }
  const open = members.find((m) => m.membership.personId === person.personId && m.membership.companyId === a.companyId && m.membership.endDate === null);
  if (open?.membership.type === 'EMPLOYEE') throw new MockError(409, 'Você já faz parte da equipe dessa empresa.');
  const m = open ?? candidate(person.personId, person.name, person.email, a.companyId);
  if (!open) {
    state.admittedMembers.push(m);
    attachMember(m);
  }
  a.membershipId = m.membership.id;
  a.invite!.usedAt = now();
  a.timeline.push(entry('ACCEPT_INVITE', person.name));
  return commit({ companyId: a.companyId, membershipId: m.membership.id, purpose: 'ADMISSION' as const, subjectId: a.id });
}

// ---------- admitido ----------

export function myAdmission(companyId: string, v: Viewer | null) {
  return detail(forAdmittee(companyId, v), 'ADMITTEE');
}

function editable(companyId: string, v: Viewer | null) {
  const a = forAdmittee(companyId, v);
  if (!admitteeCanEdit(a.status)) {
    throw new MockError(409, a.status === 'CONCLUDED' || a.status === 'CANCELLED' ? 'Essa admissão foi encerrada.' : 'O RH está revisando seus documentos. Se algo precisar de ajuste, ele devolve o item.');
  }
  return a;
}

const isValidCpf = (raw: string) => {
  const d = (raw ?? '').replace(/\D/g, '');
  if (d.length !== 11 || /^(\d)\1{10}$/.test(d)) return false;
  const dig = (len: number) => {
    let sum = 0;
    for (let i = 0; i < len; i++) sum += Number(d[i]) * (len + 1 - i);
    const r = (sum * 10) % 11;
    return r === 10 ? 0 : r;
  };
  return dig(9) === Number(d[9]) && dig(10) === Number(d[10]);
};

export function saveForm(companyId: string, v: Viewer | null, itemId: string, body: Record<string, unknown>) {
  const a = editable(companyId, v);
  const i = item(a, itemId);
  const req = byCode(i.code);
  if (req.kind !== 'FORM_SECTION') throw new MockError(422, 'Esse item não é um formulário.');
  const rec = (state.records[a.membershipId!] ??= { personal: null, sensitive: null, bankAccount: null, dependents: [], noDependents: null, transportVoucherOptIn: null });
  const form = req.formCode as FormCode;
  const need = (fields: string[]) => {
    const missing = fields.filter((f) => body[f] === undefined || body[f] === null || String(body[f]).trim() === '');
    if (missing.length) throw new MockError(400, `Confira: ${missing.join(', ')}.`);
  };
  if (form === 'PERSONAL_DATA') {
    need(['fullName', 'birthDate', 'cpf', 'postalCode', 'street', 'number', 'district', 'city', 'state', 'phone']);
    if (!isValidCpf(String(body.cpf))) throw new MockError(422, 'CPF inválido.');
    rec.personal = Object.fromEntries(Object.entries(body).map(([k, val]) => [k, val == null || val === '' ? null : String(val)]));
    rec.personal.cpf = String(body.cpf).replace(/\D/g, '');
    rec.personal.state = String(body.state).toUpperCase();
  } else if (form === 'SENSITIVE_DATA') {
    need(['raceColor', 'hasDisability']);
    if (body.hasDisability === true && !body.disabilityType) throw new MockError(422, 'Informe o tipo de deficiência.');
    rec.sensitive = { raceColor: String(body.raceColor), hasDisability: Boolean(body.hasDisability), disabilityType: body.hasDisability ? String(body.disabilityType) : null };
  } else if (form === 'BANK_ACCOUNT') {
    need(['bankCode', 'branch', 'accountNumber', 'accountType']);
    rec.bankAccount = { bankCode: String(body.bankCode), branch: String(body.branch), accountNumber: String(body.accountNumber), accountType: String(body.accountType), pixKey: body.pixKey ? String(body.pixKey) : null };
  } else if (form === 'DEPENDENTS') {
    const deps = (body.dependents as RecordView['dependents']) ?? [];
    if (Boolean(body.noDependents) === deps.length > 0) {
      throw new MockError(422, body.noDependents ? 'Você marcou que não tem dependentes, mas informou algum.' : 'Informe os dependentes ou confirme que não tem.');
    }
    for (const d of deps) {
      if (d.cpf && !isValidCpf(d.cpf)) throw new MockError(422, `CPF inválido no dependente ${d.fullName}.`);
      if (d.forIncomeTax && !d.cpf) throw new MockError(422, `O imposto de renda exige o CPF do dependente ${d.fullName}.`);
    }
    rec.dependents = deps;
    rec.noDependents = Boolean(body.noDependents);
  } else {
    need(['transportVoucherOptIn']);
    rec.transportVoucherOptIn = Boolean(body.transportVoucherOptIn);
  }
  submitItem(i);
  a.timeline.push(entry('UPDATE_RECORD', v!.name, { form }));
  return commit(detail(a, 'ADMITTEE'));
}

const ACCEPTED = ['application/pdf', 'image/jpeg', 'image/png'];

function checkFile(name: string, type: string, base64: string) {
  if (/\.hei[cf]$/i.test(name) || type === 'image/heic') {
    throw new MockError(422, 'Fotos HEIC (padrão do iPhone) ainda não são aceitas. Envie em JPEG ou PDF — na câmera do iPhone: Ajustes › Câmera › Formatos › Mais Compatível.');
  }
  if (!ACCEPTED.includes(type)) throw new MockError(422, 'Envie um arquivo PDF, JPEG ou PNG.');
  if ((base64.length * 3) / 4 > 10 * 1024 * 1024) throw new MockError(422, 'O arquivo passa de 10 MB.');
}

export function uploadFile(companyId: string, v: Viewer | null, itemId: string, name: string, type: string, base64: string) {
  const a = editable(companyId, v);
  const i = item(a, itemId);
  if (byCode(i.code).kind !== 'FILE') throw new MockError(422, 'Esse item não recebe arquivo.');
  checkFile(name, type, base64);
  submitItem(i);
  addFile(state, a, i, name, type, 'UPLOADED', base64);
  a.timeline.push(entry('UPLOAD_FILE', v!.name, { requirement: i.code }));
  return commit(detail(a, 'ADMITTEE'));
}

export function acknowledge(companyId: string, v: Viewer | null, itemId: string) {
  const a = editable(companyId, v);
  const i = item(a, itemId);
  const req = byCode(i.code);
  if (req.kind !== 'ACKNOWLEDGEMENT') throw new MockError(422, 'Esse item não é um aceite.');
  if (req.templateCode && !a.documents.some((d) => d.itemId === i.id)) {
    throw new MockError(422, 'O RH ainda não gerou esse termo. Você poderá confirmar quando ele estiver disponível.');
  }
  submitItem(i);
  i.acknowledgedAt = now();
  a.timeline.push(entry('ACKNOWLEDGE', v!.name, { requirement: i.code }));
  return commit(detail(a, 'ADMITTEE'));
}

export function submit(companyId: string, v: Viewer | null) {
  const a = forAdmittee(companyId, v);
  const missing = a.items.filter((i) => i.required && byCode(i.code).kind !== 'GENERATED_DOCUMENT' && (i.status === 'PENDING' || i.status === 'RETURNED'));
  if (missing.length) throw new MockError(422, `Ainda falta: ${missing.map((i) => byCode(i.code).label).join(', ')}.`);
  a.status = next(a.status, 'SUBMIT');
  a.submittedAt = now();
  a.timeline.push(entry('SUBMIT', v!.name));
  return commit(detail(a, 'ADMITTEE'));
}

export function ownRecord(companyId: string, v: Viewer | null): RecordView {
  const a = forAdmittee(companyId, v);
  return view(a.membershipId ? state.records[a.membershipId] : undefined, false);
}

// ---------- arquivos ----------

export function readFile(companyId: string, v: Viewer | null, fileId: string) {
  if (!v) throw forbidden();
  const a = state.admissions.find((x) => x.companyId === companyId && x.documents.some((d) => d.fileId === fileId));
  const f = state.files[fileId];
  if (!a || !f) throw new MockError(404, 'Arquivo não encontrado.');
  const own = a.membershipId === v.membership.id;
  if (!own && !(v.membership.role === 'HR' || v.membership.role === 'ADMIN')) throw new MockError(404, 'Arquivo não encontrado.');
  return { name: f.name, type: f.type, data: fromBase64(f.base64) };
}

// ---------- utilidades ----------

function view(rec: StoredRecord | undefined, mask: boolean): RecordView {
  const tail = (s: string | null | undefined) => (s ? `\u2022\u2022\u2022\u2022${s.slice(-4)}` : null);
  const maskCpf = (c: string | null | undefined) => (c && c.length === 11 ? `***.${c.slice(3, 6)}.${c.slice(6, 9)}-**` : null);
  if (!rec) return { masked: mask, personal: null, bankAccount: null, dependents: [], noDependents: null, transportVoucherOptIn: null, sensitive: null };
  return {
    masked: mask,
    personal: rec.personal && (mask ? { ...rec.personal, cpf: maskCpf(rec.personal.cpf), pisNis: tail(rec.personal.pisNis) } : rec.personal),
    bankAccount: rec.bankAccount && (mask ? { ...rec.bankAccount, accountNumber: tail(rec.bankAccount.accountNumber)!, pixKey: tail(rec.bankAccount.pixKey) } : rec.bankAccount),
    dependents: rec.dependents.map((d) => (mask ? { ...d, cpf: maskCpf(d.cpf) } : d)),
    noDependents: rec.noDependents,
    transportVoucherOptIn: rec.transportVoucherOptIn,
    sensitive: mask ? null : rec.sensitive,
  };
}

function fromBase64(b64: string) {
  const bin = atob(b64);
  return Uint8Array.from(bin, (c) => c.charCodeAt(0));
}

function slug(s: string) {
  return s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)/g, '');
}

state = load();
