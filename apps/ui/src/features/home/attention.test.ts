import { describe, expect, it } from 'vitest';
import type { DepartmentResponse, MemberResponse, MembershipRole } from '@/api/types';
import { computeAttention } from './attention';

const dept = (id: string, parentDepartmentId: string | null = null): DepartmentResponse => ({
  id,
  companyId: 'c',
  name: id.toUpperCase(),
  parentDepartmentId,
});

const member = (id: string, role: MembershipRole, departmentId: string | null, endDate: string | null = null): MemberResponse => ({
  name: id,
  email: `${id}@x.com`,
  membership: {
    id,
    personId: `p-${id}`,
    companyId: 'c',
    type: 'EMPLOYEE',
    role,
    departmentId,
    jobTitle: null,
    startDate: '2026-11-01',
    endDate,
    endReason: endDate ? 'RESIGNATION' : null,
  },
});

describe('computeAttention', () => {
  const departments = [dept('dev'), dept('mob', 'dev'), dept('com')];
  const managers = [{ departmentId: 'dev', membershipId: 'ana', since: '2026-11-01' }];
  const members = [member('ana', 'ADMIN', 'dev'), member('rh', 'HR', 'com'), member('leo', 'MEMBER', null)];

  it('lista departamentos sem gestor, com o departamento pai como detalhe', () => {
    const card = computeAttention({ role: 'HR', departments, managers, members }).find(
      (c) => c.id === 'department-without-manager',
    );
    expect(card?.title).toBe('2 departamentos sem gestor');
    expect(card?.entries).toEqual([
      { id: 'mob', label: 'MOB', detail: 'em DEV' },
      { id: 'com', label: 'COM', detail: undefined },
    ]);
  });

  it('conta só pessoas ativas sem departamento', () => {
    const withEnded = [...members, member('old', 'MEMBER', null, '2026-11-20')];
    const card = computeAttention({ role: 'HR', departments, managers, members: withEnded }).find(
      (c) => c.id === 'person-without-department',
    );
    expect(card?.title).toBe('1 pessoa sem departamento');
    expect(card?.entries.map((e) => e.id)).toEqual(['leo']);
  });

  it('avisa o ADMIN quando a empresa não tem RH, e só o ADMIN', () => {
    const noHr = members.filter((m) => m.membership.role !== 'HR');
    const ids = (role: MembershipRole) =>
      computeAttention({ role, departments, managers, members: noHr }).map((c) => c.id);
    expect(ids('ADMIN')).toContain('company-without-hr');
    expect(ids('HR')).not.toContain('company-without-hr');
  });

  it('não mostra nada para quem não pode resolver (MEMBER e MANAGER)', () => {
    expect(computeAttention({ role: 'MEMBER', departments, managers, members })).toEqual([]);
    expect(computeAttention({ role: 'MANAGER', departments, managers, members })).toEqual([]);
  });

  it('empresa arrumada não gera card', () => {
    const allManaged = departments.map((d) => ({ departmentId: d.id, membershipId: 'ana', since: '2026-11-01' }));
    const placed = members.map((m) => (m.membership.departmentId ? m : member(m.membership.id, m.membership.role, 'dev')));
    expect(computeAttention({ role: 'ADMIN', departments, managers: allManaged, members: placed })).toEqual([]);
  });
});
