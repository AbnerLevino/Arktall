// Tipos da API, espelhando os records Java dos controllers.
// O que está marcado PROPOSTA ainda não existe no backend: hoje só o mock (src/api/mocks) responde.

export type CompanyStatus = 'ACTIVE' | 'SUSPENDED' | 'CLOSED';
export type MembershipType = 'CANDIDATE' | 'EMPLOYEE';
export type MembershipRole = 'MEMBER' | 'MANAGER' | 'HR' | 'ADMIN';
export type EndReason =
  | 'RESIGNATION'
  | 'DISMISSAL_WITH_CAUSE'
  | 'DISMISSAL_WITHOUT_CAUSE'
  | 'RETIREMENT'
  | 'CONTRACT_END'
  | 'MUTUAL_AGREEMENT';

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
  role: MembershipRole;
  departmentId: Id | null;
  jobTitle: string | null;
  startDate: IsoDate | null;
  endDate: IsoDate | null;
  endReason: EndReason | null;
}

/** MembershipController.MemberResponse */
export interface MemberResponse {
  membership: MembershipResponse;
  email: string;
  /** PROPOSTA: hoje a lista traz só o e-mail; sem o nome, a tela mostraria e-mails. */
  name: string;
}

/** PROPOSTA (passo 1b, MVP-1 §5.3): `GET /api/me`. Depende da função do banco do passo 0.5. */
export interface MeResponse {
  person: { id: Id; name: string; email: string };
  platformAdmin: boolean;
  companies: MyCompany[];
}

export interface MyCompany {
  companyId: Id;
  legalName: string;
  tradeName: string | null;
  status: CompanyStatus;
  membershipType: MembershipType;
  role: MembershipRole;
}

/** PROPOSTA: `GET /api/companies/{id}/department-managers`. Hoje `department_manager` só tem atribuir/remover. */
export interface DepartmentManagerResponse {
  departmentId: Id;
  membershipId: Id;
  since: IsoDate;
}
