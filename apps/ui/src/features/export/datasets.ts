// O que pode ser exportado e como cada conjunto vira tabela. Funções puras: recebem o que a API já devolveu.

import type { DepartmentManagerResponse, DepartmentResponse, MemberResponse } from '@/api/types';
import { roleLabel } from '@/shell/workspace';
import { civilDate, type ExportTable } from './table';

export type DatasetId = 'people' | 'departments';

export const datasetLabel: Record<DatasetId, string> = {
  people: 'Pessoas',
  departments: 'Departamentos',
};

export function peopleTable(members: MemberResponse[], departments: DepartmentResponse[]): ExportTable {
  const deptName = new Map(departments.map((d) => [d.id, d.name]));
  return {
    name: datasetLabel.people,
    columns: [
      { header: 'Nome', width: 26 },
      { header: 'E-mail', width: 30 },
      { header: 'Cargo', width: 24 },
      { header: 'Departamento', width: 24 },
      { header: 'Papel no Arktall', width: 16 },
      { header: 'Início', width: 12, kind: 'date' },
    ],
    rows: members
      .filter((m) => m.membership.endDate === null)
      .map((m) => [
        m.name,
        m.email,
        m.membership.jobTitle,
        m.membership.departmentId ? (deptName.get(m.membership.departmentId) ?? null) : null,
        m.membership.role ? roleLabel[m.membership.role] : 'Candidato',
        civilDate(m.membership.startDate),
      ]),
  };
}

/** `members` null = papel sem acesso à lista de pessoas: as colunas de gestores e contagem saem da tabela. */
export function departmentsTable(
  departments: DepartmentResponse[],
  managers: DepartmentManagerResponse[],
  members: MemberResponse[] | null,
): ExportTable {
  const deptName = new Map(departments.map((d) => [d.id, d.name]));
  const parent = (d: DepartmentResponse) => (d.parentDepartmentId ? (deptName.get(d.parentDepartmentId) ?? null) : null);
  const base = [
    { header: 'Departamento', width: 28 },
    { header: 'Departamento pai', width: 24 },
  ];
  if (!members) {
    return { name: datasetLabel.departments, columns: base, rows: departments.map((d) => [d.name, parent(d)]) };
  }
  const active = members.filter((m) => m.membership.endDate === null);
  const personName = new Map(members.map((m) => [m.membership.id, m.name]));
  const managersOf = (deptId: string) =>
    managers
      .filter((g) => g.departmentId === deptId)
      .map((g) => personName.get(g.membershipId))
      .filter(Boolean)
      .join(', ');
  return {
    name: datasetLabel.departments,
    columns: [...base, { header: 'Gestores', width: 30 }, { header: 'Pessoas', width: 10 }],
    rows: departments.map((d) => [
      d.name,
      parent(d),
      managersOf(d.id) || 'sem gestor',
      active.filter((m) => m.membership.departmentId === d.id).length,
    ]),
  };
}
