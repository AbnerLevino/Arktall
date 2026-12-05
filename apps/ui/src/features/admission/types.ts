// Tipos da API de admissão, espelhando os records Java de admission/admission/AdmissionViews.java,
// AdmissionController.java, MyAdmissionController.java, RecordView.java e AdmissionHomeController.java.

import type { EmploymentType, Id, IsoDate, IsoInstant, MembershipRole } from '@/api/types';
import type { Journey, StepCode } from './journey/types';

export type AdmissionStatus = 'AWAITING_ADMITTEE' | 'IN_REVIEW' | 'RETURNED' | 'WITH_ACCOUNTANT' | 'CONCLUDED' | 'CANCELLED';
export type ItemStatus = 'PENDING' | 'SUBMITTED' | 'APPROVED' | 'RETURNED' | 'WAIVED';
export type RequirementSection =
  | 'PERSONAL'
  | 'DOCUMENTS'
  | 'CONTRACT'
  | 'HEALTH'
  | 'BENEFITS'
  | 'DEPENDENTS'
  | 'BANK'
  | 'FIRST_DAY';
export type RequirementKind = 'FORM_SECTION' | 'FILE' | 'ACKNOWLEDGEMENT' | 'GENERATED_DOCUMENT';
export type FormCode = 'PERSONAL_DATA' | 'SENSITIVE_DATA' | 'BANK_ACCOUNT' | 'DEPENDENTS' | 'BENEFITS';
export type InviteState = 'VALID' | 'EXPIRED' | 'USED' | 'REVOKED';

export interface Progress {
  resolved: number;
  total: number;
  awaitingReview: number;
  returned: number;
  pending: number;
}

export interface AdmissionSummary {
  id: Id;
  inviteeName: string;
  jobTitle: string | null;
  employmentType: EmploymentType;
  departmentId: Id | null;
  startDate: IsoDate;
  status: AdmissionStatus;
  progress: Progress;
  startsSoonWithPending: boolean;
  /** Turma a que a admissão pertence (DEC-RH-101). */
  groupId: Id | null;
}

export interface AdmissionDocument {
  id: Id;
  documentTypeCode: string;
  origin: 'GENERATED' | 'UPLOADED';
  fileId: Id;
  fileName: string | null;
  contentType: string | null;
  sizeBytes: number;
  templateVersion: number | null;
  supersedesDocumentId: Id | null;
  superseded: boolean;
  createdAt: IsoInstant;
}

export interface AdmissionItem {
  id: Id;
  code: string;
  label: string;
  helpText: string;
  kind: RequirementKind;
  formCode: FormCode | null;
  required: boolean;
  status: ItemStatus;
  returnComment: string | null;
  waiveReason: string | null;
  submittedAt: IsoInstant | null;
  reviewedAt: IsoInstant | null;
  acknowledgedAt: IsoInstant | null;
  documents: AdmissionDocument[];
  /** Só para o RH: marcado para devolver no próximo lote (DEC-RH-91). */
  returnDraft: string | null;
  /** Quem enviou: a pessoa, ou o RH quando o documento chegou por fora (DEC-RH-102). */
  submittedBy: 'ADMITTEE' | 'HR' | null;
  /** Documento gerado esperando o aceite da pessoa (fatia 5). */
  awaitingSignature: boolean;
}

export type ExamResult = 'FIT' | 'UNFIT';

/** Exame admissional: o gestor não vê o resultado (dado de saúde); notas só para o RH. */
export interface ExamView {
  clinic: string | null;
  scheduledAt: IsoInstant | null;
  result: ExamResult | null;
  notes: string | null;
  resultAt: IsoInstant | null;
}

/** Registro no eSocial como tarefa (DEC-RH-111). Só para o RH. */
export interface RegistrationView {
  event: string;
  taskId: Id | null;
  status: 'OPEN' | 'DONE' | 'CANCELLED' | null;
  dueDate: IsoDate | null;
  receiptFileId: Id | null;
  receivedAt: IsoInstant | null;
}

export interface ReturnMessage {
  subject: string;
  html: string;
  text: string;
  count: number;
}

export interface AdmissionSection {
  section: RequirementSection;
  items: AdmissionItem[];
}

export interface TimelineEntry {
  action: string;
  at: IsoInstant;
  actorName: string | null;
  details: Record<string, unknown>;
}

export interface AdmissionDetail {
  id: Id;
  inviteeName: string;
  /** Só para o RH. */
  inviteeEmail: string | null;
  status: AdmissionStatus;
  role: MembershipRole;
  employmentType: EmploymentType;
  jobTitle: string | null;
  departmentId: Id | null;
  managerMembershipId: Id | null;
  startDate: IsoDate;
  endDate: IsoDate | null;
  /** Oculto para o gestor (RN-07). */
  salaryAmount: number | null;
  weeklyHours: number | null;
  contractValue: number | null;
  firstDayNotes: string | null;
  createdAt: IsoInstant;
  submittedAt: IsoInstant | null;
  exportedAt: IsoInstant | null;
  concludedAt: IsoInstant | null;
  cancelledAt: IsoInstant | null;
  cancelReason: string | null;
  inviteAccepted: boolean;
  progress: Progress;
  sections: AdmissionSection[];
  invite: { state: InviteState; createdAt: IsoInstant; expiresAt: IsoInstant; usedAt: IsoInstant | null } | null;
  /** Só para o RH (auditoria). */
  timeline: TimelineEntry[];
  /** O caminho da admissão, calculado pelo servidor (DEC-RH-99). */
  journey: Journey;
  /** Cargo do catálogo e nível (DEC-RH-100). */
  jobPositionId: Id | null;
  jobLevel: JobLevel | null;
  groupId: Id | null;
  exam: ExamView | null;
  registration: RegistrationView | null;
}

export interface StartAdmissionRequest {
  inviteeName: string;
  inviteeEmail: string;
  role: MembershipRole;
  employmentType: EmploymentType;
  jobTitle: string | null;
  salaryAmount: number | null;
  weeklyHours: number | null;
  contractValue: number | null;
  startDate: IsoDate;
  endDate: IsoDate | null;
  departmentId: Id | null;
  managerMembershipId: Id | null;
  firstDayNotes: string | null;
  jobPositionId?: Id | null;
  jobLevel?: JobLevel | null;
}

export interface StartedResponse {
  admission: AdmissionDetail;
  inviteLink: string;
  inviteExpiresAt: IsoInstant;
}

export interface RecordView {
  masked: boolean;
  personal: Record<string, string | null> | null;
  bankAccount: { bankCode: string; branch: string; accountNumber: string; accountType: string; pixKey: string | null } | null;
  dependents: {
    fullName: string;
    birthDate: IsoDate;
    cpf: string | null;
    relationship: string;
    forIncomeTax: boolean;
    forFamilyAllowance: boolean;
  }[];
  noDependents: boolean | null;
  transportVoucherOptIn: boolean | null;
  sensitive: { raceColor: string | null; hasDisability: boolean | null; disabilityType: string | null } | null;
}

export interface InvitePreview {
  companyName: string;
  inviteeName: string | null;
  maskedEmail: string;
  purpose: 'ADMISSION' | 'TEAM';
  expiresAt: IsoInstant;
}

export interface AcceptedInvite {
  companyId: Id;
  membershipId: Id;
  purpose: 'ADMISSION' | 'TEAM';
  subjectId: Id;
}

export interface AdmissionHome {
  awaitingReview: number;
  awaitingAdmittee: number;
  startingSoon: { admissionId: Id; name: string; startDate: IsoDate; pendingItems: number; status: AdmissionStatus }[];
  arrivingInMyTeam: { admissionId: Id; name: string; jobTitle: string | null; startDate: IsoDate; departmentId: Id | null; ready: boolean }[];
}

// ---------- Combos de contrato e cargos (DEC-RH-100), espelhando ContractComboController e JobPositionController ----------

export type JobLevel = 'JUNIOR' | 'MID' | 'SENIOR' | 'SPECIALIST';
export type StepMode = 'REQUIRED' | 'OPTIONAL';

export interface ComboStep {
  code: StepCode;
  /** REQUIRED: a lei ou o contrato exigem (a empresa não desliga); OPTIONAL: política da empresa. */
  mode: StepMode;
  active: boolean;
  esocialEvent: string | null;
  dueDaysBeforeStart: number | null;
  legalBasis: string | null;
}

export interface ComboRequirement {
  code: string;
  label: string;
  section: RequirementSection;
  kind: RequirementKind;
  required: boolean;
  step: StepCode;
}

export interface ComboResponse {
  employmentType: EmploymentType;
  enabled: boolean;
  steps: ComboStep[];
  requirements: ComboRequirement[];
  /** Só no contrato de experiência. */
  trialFirstDays: number | null;
  trialSecondDays: number | null;
}

export interface UpdateComboRequest {
  enabled: boolean;
  medicalExam?: boolean | null;
  signatures?: boolean | null;
  trialFirstDays?: number | null;
  trialSecondDays?: number | null;
}

export interface JobPositionResponse {
  id: Id;
  name: string;
  family: string | null;
}

// ---------- Turma (DEC-RH-101), espelhando AdmissionController /admissions/groups ----------

export type GroupTerms = Omit<StartAdmissionRequest, 'inviteeName' | 'inviteeEmail'>;

export interface StartGroupRequest {
  name: string;
  terms: GroupTerms;
  /** startDate vazio = a data da turma. */
  people: { name: string; email: string; startDate?: IsoDate | null }[];
}

export interface GroupStartedResponse {
  id: Id;
  name: string;
  admissions: StartedResponse[];
}

export interface GroupResponse {
  id: Id;
  name: string;
  employmentType: EmploymentType;
  startDate: IsoDate;
  admissions: AdmissionSummary[];
}
