// Layout 04 do laboratório: sem menu lateral do app; o contexto da tela fica numa trilha no topo do conteúdo.
//   Empresa / RH ▾ / Admissões / Carla Mendes
// O elo do app abre as páginas dele (um nível só, nada escondido fundo); o elo da página leva de volta à lista; o
// último elo vem da rota (handle.crumb), ex.: o nome da pessoa no detalhe da admissão.

import { Check, ChevronDown, ChevronRight, Layers, type LucideIcon } from 'lucide-react';
import type { ReactNode } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { Badge } from '@/components/ui/badge';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { selectionHover } from '@/components/ui/selection';
import { cn } from '@/lib/cn';
import { activeNavItem, appPath, visibleNav, type AppDef } from './apps';
import { CompanySwitcher } from './CompanySwitcher';
import { useRouteHandle } from './routeHandle';
import { hasCompanyChoice, useWorkspace } from './workspace';

const crumb = 'flex h-8 min-w-0 items-center gap-1.5 rounded-select px-2.5 text-item outline-none focus-visible:ring-2 focus-visible:ring-brand';

export function ContextTrail({ app, className }: { app: AppDef; className?: string }) {
  const { me, company, role } = useWorkspace();
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { crumb: Last } = useRouteHandle();
  const nav = visibleNav(app, role);
  const page = activeNavItem(app, pathname);
  const pathOf = (navPath = '') => appPath(app, company?.companyId ?? null, navPath);
  const AppIcon = app.icon;

  const last = !Last ? null : typeof Last === 'string' ? Last : <Last />;
  // A página é o fim da trilha quando não há elo abaixo dela; senão, vira link de volta.
  const pageIsLast = !last;

  return (
    <nav
      aria-label="Onde você está"
      className={cn('mb-6 flex h-10 min-w-0 items-center gap-0.5 overflow-x-auto [scrollbar-width:none] animate-[fade-in_150ms_ease-out]', className)}
    >
      {company && hasCompanyChoice(me) && (
        <>
          <div className="shrink-0">
            <CompanySwitcher appId={app.id} compact />
          </div>
          <Separator />
        </>
      )}

      {/* App: abre as páginas dele. Sem páginas (Início), é só o nome. */}
      {nav.length === 0 ? (
        <span className={cn(crumb, 'font-medium')} aria-current="page">
          <AppIcon className="size-4 shrink-0 text-brand-light" />
          {app.label}
        </span>
      ) : (
        <DropdownMenu>
          <DropdownMenuTrigger className={cn(crumb, selectionHover, 'shrink-0 font-medium')}>
            {/* Ícone próprio do seletor (não repete o de nenhuma página da lista que ele abre). */}
            <Layers className="size-4 shrink-0 text-brand-light" />
            {app.label}
            <ChevronDown className="size-3.5 text-muted" />
          </DropdownMenuTrigger>
          <DropdownMenuContent align="start">
            <DropdownMenuLabel>{app.label}</DropdownMenuLabel>
            {nav.map((item) => {
              const Icon = item.icon;
              return (
                <DropdownMenuItem key={item.path} disabled={item.soon} onSelect={() => navigate(pathOf(item.path))}>
                  <Icon className="size-4" />
                  {item.label}
                  {item.soon && <Badge className="ml-auto whitespace-nowrap">em breve</Badge>}
                  {item === page && <Check className="ml-auto size-4" />}
                </DropdownMenuItem>
              );
            })}
          </DropdownMenuContent>
        </DropdownMenu>
      )}

      {page && (
        <>
          <Separator />
          {/* Ícone + nome, como no menu lateral do app. */}
          {pageIsLast ? (
            <Current icon={page.icon}>{page.label}</Current>
          ) : (
            <Link to={pathOf(page.path)} className={cn(crumb, selectionHover, 'shrink-0 text-muted hover:text-text')}>
              <page.icon className="size-4 shrink-0" />
              {page.label}
            </Link>
          )}
        </>
      )}

      {last && (
        <>
          <Separator />
          <Current>{last}</Current>
        </>
      )}
    </nav>
  );
}

function Current({ icon: Icon, children }: { icon?: LucideIcon; children: ReactNode }) {
  return (
    <span aria-current="page" className={cn(crumb, 'font-medium')}>
      {Icon && <Icon className="size-4 shrink-0 text-brand-light" />}
      <span className="truncate">{children}</span>
    </span>
  );
}

function Separator() {
  return <ChevronRight aria-hidden className="size-3.5 shrink-0 text-muted/60" />;
}
