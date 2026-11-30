// Respostas simuladas da API. Cada handler imita a regra de acesso do controller real
// (ex.: lista de pessoas só para HR/ADMIN), para a tela já nascer respeitando "cada um vê só o que pode".

import { http, HttpResponse, delay } from 'msw';
import type { MeResponse, MembershipRole } from '@/api/types';
import { companies, departmentManagers, departments, members, personas, platformAdmins } from './data';
import { currentPersonaId } from './persona';
import { admissionHandlers } from './admissionHandlers';

function roleIn(companyId: string): MembershipRole | null {
  const personId = currentPersonaId();
  const m = members.find((x) => x.membership.personId === personId && x.membership.companyId === companyId);
  return m && m.membership.endDate === null && m.membership.type === 'EMPLOYEE' ? m.membership.role : null;
}

const forbidden = () => HttpResponse.json({ message: 'Sem permissão nesta empresa.' }, { status: 403 });

export const handlers = [
  ...admissionHandlers,

  // PROPOSTA (passo 1b)
  http.get('/api/me', async () => {
    await delay(150);
    const personId = currentPersonaId();
    const persona = personas.find((p) => p.personId === personId) ?? personas[0];
    const me: MeResponse = {
      person: { id: persona.personId, name: persona.name, email: persona.email },
      platformAdmin: platformAdmins.has(persona.personId),
      companies: members
        .filter((m) => m.membership.personId === persona.personId && m.membership.endDate === null)
        .map((m) => {
          const c = companies.find((x) => x.id === m.membership.companyId)!;
          return {
            companyId: c.id,
            legalName: c.legalName,
            tradeName: c.tradeName,
            status: c.status,
            membershipId: m.membership.id,
            membershipType: m.membership.type,
            role: m.membership.role,
          };
        }),
    };
    return HttpResponse.json(me);
  }),

  // Existe: CompanyController.get
  http.get('/api/companies/:companyId', async ({ params }) => {
    await delay(100);
    const companyId = String(params.companyId);
    if (!roleIn(companyId)) return forbidden();
    return HttpResponse.json(companies.find((c) => c.id === companyId));
  }),

  // Existe: CompanyController.search (só platform_admin)
  http.get('/api/companies', async ({ request }) => {
    await delay(150);
    if (!platformAdmins.has(currentPersonaId())) {
      return HttpResponse.json({ message: 'Só a Arktall acessa o Painel.' }, { status: 403 });
    }
    const q = (new URL(request.url).searchParams.get('q') ?? '').toLowerCase();
    return HttpResponse.json(
      companies.filter((c) => `${c.legalName} ${c.tradeName ?? ''} ${c.taxId}`.toLowerCase().includes(q)),
    );
  }),

  // Existe: DepartmentController.list (qualquer pessoa da empresa)
  http.get('/api/companies/:companyId/departments', async ({ params }) => {
    await delay(120);
    const companyId = String(params.companyId);
    if (!roleIn(companyId)) return forbidden();
    return HttpResponse.json(departments.filter((d) => d.companyId === companyId));
  }),

  // Existe: MembershipController.list (HR/ADMIN). O campo `name` é PROPOSTA.
  http.get('/api/companies/:companyId/memberships', async ({ params }) => {
    await delay(120);
    const companyId = String(params.companyId);
    const role = roleIn(companyId);
    if (role !== 'HR' && role !== 'ADMIN') return forbidden();
    return HttpResponse.json(members.filter((m) => m.membership.companyId === companyId));
  }),

  // PROPOSTA: leitura dos gestores de departamento.
  http.get('/api/companies/:companyId/department-managers', async ({ params }) => {
    await delay(120);
    const companyId = String(params.companyId);
    if (!roleIn(companyId)) return forbidden();
    const ids = new Set(departments.filter((d) => d.companyId === companyId).map((d) => d.id));
    return HttpResponse.json(departmentManagers.filter((dm) => ids.has(dm.departmentId)));
  }),
];
