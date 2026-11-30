// Tipos da API, espelhando os records Java dos controllers.
// O que está marcado PROPOSTA ainda não existe no backend: hoje só o mock (src/api/mocks) responde.

export type CompanyStatus = 'ACTIVE' | 'SUSPENDED' | 'CLOSED';
export type MembershipType = 'CANDIDATE' | 'EMPLOYEE';
export type MembershipRole = 'MEMBER' | 'MANAGER' | 'HR' | 'ADMIN';
/** Tipo de contrato (DEC-RH-53/66) — o motivo de término mora no contrato, não no vínculo. */
export type EmploymentType =
  | 'CLT'
  | 'CLT_TRIAL'
  | 'CLT_FIXED_TERM'
  | 'APPRENTICE'
  | 'INTERN'
  | 'TEMPORARY'
  | 'CONTRACTOR';

/** UUID serializado. */
export type Id = string;
/** `LocalDate` serializado (AAAA-MM-DD). */
export type IsoDate = string;
/** `Instant` serializado. */
export type IsoInstant = string;

/** CompanyController.CompanyResponse */
export interface CompanyResponse {
  id: Id;
  legalName: string;
  tradeName: string | null;
  taxId: string;
  status: CompanyStatus;
  createdAt: IsoInstant;
  updatedAt: IsoInstant;
}

/** DepartmentController.DepartmentResponse */
export interface DepartmentResponse {
  id: Id;
  companyId: Id;
  name: string;
  parentDepartmentId: Id | null;
}

/** MembershipController.MembershipResponse */
export interface MembershipResponse {
  id: Id;
  personId: Id;
  companyId: Id;
  type: MembershipType;
  /** Vazio para candidato (RI-01). */
  role: MembershipRole | null;
  departmentId: Id | null;
  jobTitle: string | null;
  startDate: IsoDate | null;
  endDate: IsoDate | null;
}

/** MembershipController.MemberResponse */
export interface MemberResponse {
  membership: MembershipResponse;
  email: string;
  /** PROPOSTA: hoje a lista traz só o e-mail; sem o nome, a tela mostraria e-mails. */
  name: string;
}

/** MeController.MeResponse — `GET /api/me` (passo 1b, pela função do banco do passo 0.5). */
export interface MeResponse {
  /** `name` é opcional na conta; as telas caem no e-mail quando faltar. */
  person: { id: Id; name: string | null; email: string };
  platformAdmin: boolean;
  companies: MyCompany[];
}

export interface MyCompany {
  companyId: Id;
  legalName: string;
  tradeName: string | null;
  status: CompanyStatus;
  membershipId: Id;
  membershipType: MembershipType;
  /** Vazio para candidato (RI-01): o admitido entra sem papel. */
  role: MembershipRole | null;
}

/** PROPOSTA: `GET /api/companies/{id}/department-managers`. Hoje `department_manager` só tem atribuir/remover. */
export interface DepartmentManagerResponse {
  departmentId: Id;
  membershipId: Id;
  since: IsoDate;
}
