// Manifesto de apps: a única lista de tudo que aparece na barra de apps.
// Segue a DEC-RH-51: o núcleo (Início, Organização) está sempre ligado e não é módulo; módulos (RH, Acessos...)
// são agrupados à parte; o Painel Arktall é da plataforma e só existe para o platform_admin.
// App novo = uma entrada aqui + as rotas dele em router.tsx.

import {
  Building2,
  FileText,
  House,
  KeyRound,
  LayoutGrid,
  Network,
  ShieldCheck,
  Sparkles,
  UserMinus,
  UserPlus,
  Settings2,
  Users,
  type LucideIcon,
} from 'lucide-react';
import type { MeResponse, MembershipRole } from '@/api/types';

export type AppKind = 'core' | 'module' | 'platform';

export interface NavItem {
  label: string;
  /** Relativo à base do app. Vazio = página inicial do app. */
  path: string;
  icon: LucideIcon;
  /** Sem `roles`, qualquer pessoa da empresa vê. */
  roles?: MembershipRole[];
  /** Planejado, ainda não construído: aparece apagado. */
  soon?: boolean;
}

export interface AppDef {
  id: string;
  label: string;
  description: string;
  icon: LucideIcon;
  kind: AppKind;
  /** `soon` aparece na barra, apagado, para mostrar para onde o produto vai; não abre. */
  status: 'ready' | 'soon';
  /** Quem vê o app dentro da empresa. Sem `roles`, todos. */
  roles?: MembershipRole[];
  nav: NavItem[];
}

const HR_ADMIN: MembershipRole[] = ['HR', 'ADMIN'];

export const apps: AppDef[] = [
  {
    id: 'inicio',
    label: 'Início',
    description: 'O que precisa da sua atenção hoje',
    icon: House,
    kind: 'core',
    status: 'ready',
    nav: [],
  },
  {
    id: 'organizacao',
    label: 'Organização',
    description: 'Pessoas, departamentos e dados da empresa',
    icon: Network,
    kind: 'core',
    status: 'ready',
    nav: [
      { label: 'Pessoas', path: 'pessoas', icon: Users, roles: HR_ADMIN },
      { label: 'Departamentos', path: 'departamentos', icon: Network },
      { label: 'Empresa', path: 'empresa', icon: Building2, roles: ['ADMIN'] },
    ],
  },
  {
    id: 'rh',
    label: 'RH',
    description: 'Admissão, contratos e desligamento',
    icon: Sparkles,
    kind: 'module',
    status: 'ready',
    roles: HR_ADMIN,
    nav: [
      { label: 'Visão geral', path: '', icon: Sparkles },
      { label: 'Admissões', path: 'admissoes', icon: UserPlus },
      { label: 'Contratos', path: 'contratos', icon: FileText, soon: true },
      { label: 'Desligamentos', path: 'desligamentos', icon: UserMinus, soon: true },
      { label: 'Configurações', path: 'configuracoes', icon: Settings2 },
    ],
  },
  {
    id: 'acessos',
    label: 'Acessos',
    description: 'Quem acessa o quê, desde o primeiro dia até o desligamento',
    icon: KeyRound,
    kind: 'module',
    status: 'soon',
    roles: HR_ADMIN,
    nav: [],
  },
  {
    id: 'painel',
    label: 'Painel Arktall',
    description: 'Empresas clientes e ativação',
    icon: ShieldCheck,
    kind: 'platform',
    status: 'ready',
    nav: [{ label: 'Empresas', path: '', icon: LayoutGrid }],
  },
];

/** Apps de empresa que esta pessoa vê com este papel (cada um vê só o que pode — DEC-RH-35). */
export function companyApps(role: MembershipRole | null): AppDef[] {
  return apps.filter((a) => a.kind !== 'platform' && (!a.roles || (role !== null && a.roles.includes(role))));
}

export function platformApps(me: MeResponse): AppDef[] {
  return me.platformAdmin ? apps.filter((a) => a.kind === 'platform') : [];
}

export function visibleNav(app: AppDef, role: MembershipRole | null): NavItem[] {
  return app.nav.filter((n) => !n.roles || (role !== null && n.roles.includes(role)));
}

/**
 * Página do app em que a pessoa está, pelo segmento logo depois do app no endereço. Subpáginas contam como a página
 * de cima (o detalhe de uma admissão está em Admissões). `pathname` no formato /c/:companyId/:app/:pagina/...
 */
export function activeNavItem(app: AppDef, pathname: string): NavItem | null {
  const parts = pathname.split('/');
  const segment = app.kind === 'platform' ? (parts[2] ?? '') : (parts[4] ?? '');
  return app.nav.find((n) => n.path === segment) ?? null;
}

/** Endereço de um app. Apps de empresa vivem em /c/:companyId/...; o Painel, fora de qualquer empresa. */
export function appPath(app: AppDef, companyId: string | null, navPath = ''): string {
  const base = app.kind === 'platform' ? `/${app.id}` : `/c/${companyId}/${app.id}`;
  return navPath ? `${base}/${navPath}` : base;
}
