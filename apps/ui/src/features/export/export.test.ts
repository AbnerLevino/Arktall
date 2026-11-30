import { describe, expect, it } from 'vitest';
import { departmentManagers, departments, members } from '@/api/mocks/data';
import { departmentsTable, peopleTable } from './datasets';
import { exportFileName, sheetName } from './formats';
import { civilDate } from './table';

const arktallDepts = departments.filter((d) => d.companyId === 'company-arktall');
const arktallMembers = members.filter((m) => m.membership.companyId === 'company-arktall');

describe('exportação', () => {
  it('converte data civil sem deslocar o dia pelo fuso', () => {
    expect(civilDate('2026-11-03')?.toISOString()).toBe('2026-11-03T00:00:00.000Z');
    expect(civilDate(null)).toBeNull();
  });

  it('monta nome de arquivo sem acento nem espaço', () => {
    expect(exportFileName('Arktall', ['Pessoas', 'Departamentos'], 'xlsx', new Date(2026, 10, 30))).toBe(
      'arktall-pessoas-departamentos-2026-11-30.xlsx',
    );
    expect(exportFileName('Nimbus Software S.A.', ['Ações'], 'csv', new Date(2026, 0, 5))).toBe(
      'nimbus-software-s-a-acoes-2026-01-05.csv',
    );
  });

  it('respeita os limites do nome da aba do Excel', () => {
    expect(sheetName('a/b:c')).toBe('a b c');
    expect(sheetName('x'.repeat(40))).toHaveLength(31);
  });

  it('exporta pessoas com departamento por nome e papel em português', () => {
    const t = peopleTable(arktallMembers, arktallDepts);
    expect(t.rows).toHaveLength(arktallMembers.length);
    const pedro = t.rows.find((r) => r[0] === 'Pedro Henrique')!;
    expect(pedro[3]).toBe('Desenvolvimento');
    expect(pedro[4]).toBe('Gestor');
    const lucas = t.rows.find((r) => r[0] === 'Lucas Martins')!;
    expect(lucas[3]).toBeNull();
  });

  it('departamentos: gestores e contagem só para quem vê a lista de pessoas', () => {
    const full = departmentsTable(arktallDepts, departmentManagers, arktallMembers);
    expect(full.columns.map((c) => c.header)).toContain('Gestores');
    expect(full.rows.find((r) => r[0] === 'Mobile')?.[2]).toBe('sem gestor');
    expect(full.rows.find((r) => r[0] === 'Mobile')?.[1]).toBe('Desenvolvimento');

    const limited = departmentsTable(arktallDepts, departmentManagers, null);
    expect(limited.columns).toHaveLength(2);
    expect(limited.rows.every((r) => r.length === 2)).toBe(true);
  });
});
