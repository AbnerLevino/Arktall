// Contexto da área de trabalho: quem sou e em qual empresa estou agora.

import { createContext, useContext } from 'react';
import type { MeResponse, MembershipRole, MyCompany } from '@/api/types';

export interface Workspace {
  me: MeResponse;
  /** null fora de empresa (Painel Arktall, área pessoal). */
  company: MyCompany | null;
  role: MembershipRole | null;
}

export const WorkspaceContext = createContext<Workspace | null>(null);

export function useWorkspace(): Workspace {
  const ws = useContext(WorkspaceContext);
  if (!ws) throw new Error('WorkspaceContext ausente');
  return ws;
}

/** Variante para telas que só existem dentro de uma empresa. */
export function useCompanyWorkspace(): Workspace & { company: MyCompany } {
  const ws = useWorkspace();
  if (!ws.company) throw new Error('Tela de empresa aberta fora de uma empresa');
  return ws as Workspace & { company: MyCompany };
}

const LAST_COMPANY_KEY = 'arktall.lastCompanyId';

export function rememberCompany(companyId: string) {
  try {
    localStorage.setItem(LAST_COMPANY_KEY, companyId);
  } catch {
    // preferência só de conveniência
  }
}

export function lastCompany(me: MeResponse): MyCompany | null {
  let saved: string | null = null;
  try {
    saved = localStorage.getItem(LAST_COMPANY_KEY);
  } catch {
    // idem
  }
  return me.companies.find((c) => c.companyId === saved) ?? me.companies[0] ?? null;
}

export function companyName(c: { tradeName: string | null; legalName: string }) {
  return c.tradeName ?? c.legalName;
}

export const roleLabel: Record<MembershipRole, string> = {
  ADMIN: 'Administrador',
  HR: 'RH',
  MANAGER: 'Gestor',
  MEMBER: 'Colaborador',
};

/** Nome para a tela: o nome da conta, ou o e-mail quando a pessoa ainda não informou o nome. */
export function displayName(person: { name: string | null; email: string }) {
  return person.name?.trim() || person.email;
}

/** A pessoa trabalha em mais de uma empresa: só então a casca mostra o seletor de empresa. */
export function hasCompanyChoice(me: MeResponse) {
  return me.companies.length > 1;
}
