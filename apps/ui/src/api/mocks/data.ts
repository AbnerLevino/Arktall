// Dados simulados. A forma segue exatamente os tipos de src/api/types.ts, que espelham o Java.
// Ids fixos e legíveis para facilitar depuração; o backend usa UUID.

import type {
  CompanyResponse,
  DepartmentManagerResponse,
  DepartmentResponse,
  MemberResponse,
  MembershipRole,
} from '@/api/types';

const ARKTALL = 'company-arktall';
const NIMBUS = 'company-nimbus';

export const companies: CompanyResponse[] = [
  {
    id: ARKTALL,
    legalName: 'Arktall Tecnologia Ltda.',
    tradeName: 'Arktall',
    taxId: '12345678000190',
    status: 'ACTIVE',
    createdAt: '2026-11-01T12:00:00Z',
    updatedAt: '2026-11-01T12:00:00Z',
  },
  {
    id: NIMBUS,
    legalName: 'Nimbus Software S.A.',
    tradeName: 'Nimbus',
    taxId: '98765432000110',
    status: 'ACTIVE',
    createdAt: '2026-11-10T12:00:00Z',
    updatedAt: '2026-11-10T12:00:00Z',
  },
];

function dept(id: string, companyId: string, name: string, parentDepartmentId: string | null = null): DepartmentResponse {
  return { id, companyId, name, parentDepartmentId };
}

export const departments: DepartmentResponse[] = [
  dept('d-dir', ARKTALL, 'Diretoria'),
  dept('d-dev', ARKTALL, 'Desenvolvimento'),
  dept('d-plat', ARKTALL, 'Plataforma', 'd-dev'),
  dept('d-mob', ARKTALL, 'Mobile', 'd-dev'),
  dept('d-com', ARKTALL, 'Comercial'),
  dept('d-sup', ARKTALL, 'Suporte'),
  dept('d-adm', ARKTALL, 'Administrativo e Financeiro'),
  dept('n-eng', NIMBUS, 'Engenharia'),
  dept('n-ops', NIMBUS, 'Operações'),
];

interface Seed {
  id: string;
  personId: string;
  companyId: string;
  name: string;
  email: string;
  role: MembershipRole;
  departmentId: string | null;
  jobTitle: string | null;
  startDate: string;
}

function member(s: Seed): MemberResponse {
  return {
    name: s.name,
    email: s.email,
    membership: {
      id: s.id,
      personId: s.personId,
      companyId: s.companyId,
      type: 'EMPLOYEE',
      role: s.role,
      departmentId: s.departmentId,
      jobTitle: s.jobTitle,
      startDate: s.startDate,
      endDate: null,
    },
  };
}

export const members: MemberResponse[] = [
  member({ id: 'm-marina', personId: 'p-marina', companyId: ARKTALL, name: 'Marina Costa', email: 'marina@arktall.com.br', role: 'ADMIN', departmentId: 'd-dir', jobTitle: 'Diretora', startDate: '2026-11-01' }),
  member({ id: 'm-julia', personId: 'p-julia', companyId: ARKTALL, name: 'Júlia Souza', email: 'julia@arktall.com.br', role: 'MEMBER', departmentId: 'd-plat', jobTitle: 'Desenvolvedora', startDate: '2026-11-03' }),
  member({ id: 'm-pedro', personId: 'p-pedro', companyId: ARKTALL, name: 'Pedro Henrique', email: 'pedro@arktall.com.br', role: 'MANAGER', departmentId: 'd-dev', jobTitle: 'Tech lead', startDate: '2026-11-03' }),
  member({ id: 'm-camila', personId: 'p-camila', companyId: ARKTALL, name: 'Camila Rocha', email: 'camila@arktall.com.br', role: 'MEMBER', departmentId: 'd-mob', jobTitle: 'Desenvolvedora mobile', startDate: '2026-11-05' }),
  member({ id: 'm-lucas', personId: 'p-lucas', companyId: ARKTALL, name: 'Lucas Martins', email: 'lucas@arktall.com.br', role: 'MEMBER', departmentId: null, jobTitle: 'Analista de suporte', startDate: '2026-11-17' }),
  member({ id: 'm-bia', personId: 'p-bia', companyId: ARKTALL, name: 'Beatriz Nunes', email: 'beatriz@arktall.com.br', role: 'MEMBER', departmentId: null, jobTitle: 'Executiva de vendas', startDate: '2026-11-24' }),
  member({ id: 'm-andre', personId: 'p-andre', companyId: ARKTALL, name: 'André Pires', email: 'andre@arktall.com.br', role: 'MEMBER', departmentId: 'd-adm', jobTitle: 'Analista financeiro', startDate: '2026-11-10' }),
  member({ id: 'n-marina', personId: 'p-marina', companyId: NIMBUS, name: 'Marina Costa', email: 'marina@arktall.com.br', role: 'HR', departmentId: 'n-ops', jobTitle: 'Consultora de RH', startDate: '2026-11-12' }),
  member({ id: 'n-rafael', personId: 'p-rafael', companyId: NIMBUS, name: 'Rafael Lima', email: 'rafael@nimbus.dev', role: 'HR', departmentId: 'n-ops', jobTitle: 'Analista de RH', startDate: '2026-11-10' }),
  member({ id: 'n-tati', personId: 'p-tati', companyId: NIMBUS, name: 'Tatiane Melo', email: 'tatiane@nimbus.dev', role: 'MANAGER', departmentId: 'n-eng', jobTitle: 'Gerente de engenharia', startDate: '2026-11-10' }),
];

// Arktall: Desenvolvimento e Plataforma têm gestor; Mobile, Comercial, Suporte e Administrativo não.
export const departmentManagers: DepartmentManagerResponse[] = [
  { departmentId: 'd-dir', membershipId: 'm-marina', since: '2026-11-01' },
  { departmentId: 'd-dev', membershipId: 'm-pedro', since: '2026-11-03' },
  { departmentId: 'd-plat', membershipId: 'm-pedro', since: '2026-11-03' },
  { departmentId: 'n-eng', membershipId: 'n-tati', since: '2026-11-10' },
  { departmentId: 'n-ops', membershipId: 'n-rafael', since: '2026-11-10' },
];

export const platformAdmins = new Set(['p-marina']);

/** Pessoas de teste: cada uma mostra um caso da casca (seletor de empresa, Painel, Início vazio, sem empresa). */
export const personas = [
  { personId: 'p-marina', name: 'Marina Costa', email: 'marina@arktall.com.br', hint: 'platform_admin, duas empresas' },
  { personId: 'p-rafael', name: 'Rafael Lima', email: 'rafael@nimbus.dev', hint: 'RH, uma empresa' },
  { personId: 'p-julia', name: 'Júlia Souza', email: 'julia@arktall.com.br', hint: 'colaboradora (MEMBER)' },
  { personId: 'p-pedro', name: 'Pedro Henrique', email: 'pedro@arktall.com.br', hint: 'gestor (MANAGER)' },
  { personId: 'p-beatriz', name: 'Beatriz Souza', email: 'beatriz.souza@gmail.com', hint: 'convidada para admissão' },
  { personId: 'p-carla', name: 'Carla Mendes', email: 'carla.mendes@gmail.com', hint: 'admitida, em revisão' },
  { personId: 'p-diego', name: 'Diego Alves', email: 'diego@gmail.com', hint: 'sem empresa' },
] as const;
