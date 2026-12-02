// Navegação do app aberto. Muda a cada app; a navegação global (barra de apps ou cabeçalho) fica fixa.
// Laboratório de layouts: `collapsible` (layout 02) recolhe o menu para só os ícones; `standalone` (layout 03) é o
// menu sem a barra de apps ao lado. Nos dois, em tela estreita o menu recolhe sozinho. Sem nenhum dos dois, é a
// estrutura original, intocada.

import { PanelLeftClose, PanelLeftOpen } from 'lucide-react';
import { NavLink } from 'react-router';
import { Badge } from '@/components/ui/badge';
import { navItem, selectionHover, selectionItem } from '@/components/ui/selection';
import { cn } from '@/lib/cn';
import { appPath, visibleNav, type AppDef } from './apps';
import { CompanySwitcher } from './CompanySwitcher';
import { setSidebarCollapsed, useNarrowScreen, useSidebarCollapsed } from './navigationLayout';
import { hasCompanyChoice, useWorkspace } from './workspace';

/** Some quando o menu recolhe, no mesmo tempo da largura (sem deslocar os ícones). */
const fade = (compact: boolean) => cn('whitespace-nowrap transition-opacity duration-200', compact && 'opacity-0');

export function AppSidebar({ app, collapsible, standalone }: { app: AppDef; collapsible?: boolean; standalone?: boolean }) {
  const { me, company, role } = useWorkspace();
  const nav = visibleNav(app, role);
  const collapsed = useSidebarCollapsed();
  const narrow = useNarrowScreen();
  const compact = !!((collapsible && collapsed) || ((collapsible || standalone) && narrow));

  return (
    // Flutuante como a barra de apps: 8px em cima e embaixo; à esquerda, o respiro já vem da barra (ou do ml-2 quando
    // ela não existe).
    <aside
      aria-label={`Menu de ${app.label}`}
      className={cn(
        'my-2 flex shrink-0 flex-col overflow-hidden rounded-card border border-border bg-surface shadow-xs',
        standalone && 'ml-2',
        collapsible || standalone ? cn('transition-[width] duration-200 ease-out', compact ? 'w-14' : 'w-60') : 'w-60',
      )}
    >
      {(app.kind === 'platform' || hasCompanyChoice(me)) && (
      <div className="border-b border-border p-2">
        {app.kind === 'platform' ? (
          <div className={cn('px-2 py-1.5', fade(compact))}>
            <span className="block text-sm font-semibold">Arktall</span>
            <span className="block text-xs text-muted">Plataforma · fora de qualquer empresa</span>
          </div>
        ) : (
          <CompanySwitcher appId={app.id} />
        )}
      </div>
      )}

      <div className="px-4 pb-2 pt-5">
        <h2 className={cn('text-xs font-semibold uppercase tracking-wider text-muted', fade(compact))}>{app.label}</h2>
      </div>

      <ul className="flex flex-col gap-0.5 px-2">
        {nav.length === 0 && <li className={cn('px-2 text-sm text-muted', compact && 'hidden')}>{app.description}</li>}
        {nav.map((item) => {
          const Icon = item.icon;
          const label = item.soon ? `${item.label} (em breve)` : item.label;
          if (item.soon) {
            return (
              <li key={item.path} title={compact ? label : undefined} className={cn(selectionItem, 'gap-2.5 text-muted/60')}>
                <Icon className="size-4 shrink-0" />
                <span className={fade(compact)}>{item.label}</span>
                <Badge className={cn('ml-auto whitespace-nowrap', fade(compact))}>em breve</Badge>
              </li>
            );
          }
          return (
            <li key={item.path}>
              <NavLink
                to={appPath(app, company?.companyId ?? null, item.path)}
                end
                title={compact ? label : undefined}
                aria-label={compact ? label : undefined}
                className={({ isActive }) => navItem(isActive, 'gap-2.5')}
              >
                <Icon className="size-4 shrink-0" />
                <span className={fade(compact)}>{item.label}</span>
              </NavLink>
            </li>
          );
        })}
      </ul>

      {/* Recolher/expandir (layout 02). Em tela estreita o menu já fica recolhido e o botão sai. */}
      {collapsible && !narrow && (
        <div className="mt-auto p-2">
          <button
            type="button"
            onClick={() => setSidebarCollapsed(!collapsed)}
            aria-expanded={!collapsed}
            aria-label={collapsed ? 'Expandir menu' : 'Recolher menu'}
            title={collapsed ? 'Expandir menu' : 'Recolher menu'}
            className={cn(selectionItem, selectionHover, 'w-full gap-2.5 text-muted hover:text-text')}
          >
            {collapsed ? <PanelLeftOpen className="size-4 shrink-0" /> : <PanelLeftClose className="size-4 shrink-0" />}
            <span className={fade(compact)}>Recolher menu</span>
          </button>
        </div>
      )}
    </aside>
  );
}
