// "O que precisa da sua atenção" (DEC-RH-35, princípio 2): cards calculados a partir do que já existe.
// Embrião do "Hoje". Função pura: recebe as listas e devolve os cards, sem saber de tela nem de rede.

import type { DepartmentManagerResponse, DepartmentResponse, MemberResponse, MembershipRole } from '@/api/types';

export interface AttentionEntry {
  id: string;
  label: string;
  detail?: string;
}

export interface AttentionCard {
  id: 'department-without-manager' | 'person-without-department' | 'company-without-hr';
  title: string;
  description: string;
  entries: AttentionEntry[];
  /** Caminho relativo à empresa (ex.: "organizacao/departamentos"). */
  action: { label: string; to: string } | { label: string; soon: true };
}

export interface AttentionInput {
  role: MembershipRole;
  departments: DepartmentResponse[];
  managers: DepartmentManagerResponse[];
  /** Só HR/ADMIN recebem a lista de pessoas. */
  members: MemberResponse[];
}

const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`;

export function computeAttention({ role, departments, managers, members }: AttentionInput): AttentionCard[] {
  // Cada um vê só o que pode resolver: por ora, quem arruma a organização é HR/ADMIN.
  if (role !== 'HR' && role !== 'ADMIN') return [];

  const cards: AttentionCard[] = [];
  const active = members.filter((m) => m.membership.type === 'EMPLOYEE' && m.membership.endDate === null);

  const managed = new Set(managers.map((m) => m.departmentId));
  const withoutManager = departments.filter((d) => !managed.has(d.id));
  if (withoutManager.length > 0) {
    const byId = new Map(departments.map((d) => [d.id, d]));
    cards.push({
      id: 'department-without-manager',
      title: plural(withoutManager.length, 'departamento sem gestor', 'departamentos sem gestor'),
      description: 'Defina quem responde por cada área. É o gestor que vai acompanhar a equipe e aprovar os pedidos dela.',
      entries: withoutManager.map((d) => ({
        id: d.id,
        label: d.name,
        detail: d.parentDepartmentId ? `em ${byId.get(d.parentDepartmentId)?.name ?? '—'}` : undefined,
      })),
      action: { label: 'Ver departamentos', to: 'organizacao/departamentos' },
    });
  }

  const withoutDepartment = active.filter((m) => m.membership.departmentId === null);
  if (withoutDepartment.length > 0) {
    cards.push({
      id: 'person-without-department',
      title: plural(withoutDepartment.length, 'pessoa sem departamento', 'pessoas sem departamento'),
      description: 'Quem não está em nenhum departamento fica sem gestor e fora da estrutura da empresa.',
      entries: withoutDepartment.map((m) => ({
        id: m.membership.id,
        label: m.name,
        detail: m.membership.jobTitle ?? undefined,
      })),
      action: { label: 'Ver pessoas', to: 'organizacao/pessoas' },
    });
  }

  if (role === 'ADMIN' && !active.some((m) => m.membership.role === 'HR')) {
    cards.push({
      id: 'company-without-hr',
      title: 'Sua empresa ainda não tem RH no Arktall',
      description: 'Convide quem cuida das pessoas para montar a equipe e os departamentos com você.',
      entries: [],
      action: { label: 'Convidar RH', soon: true },
    });
  }

  return cards;
}
