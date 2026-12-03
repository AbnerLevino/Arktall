// Navegação do app aberto. Muda a cada app; a navegação global (barra de apps ou cabeçalho) fica fixa.
// Laboratório de layouts: `collapsible` (layout 02) recolhe o menu para só os ícones; `standalone` (layout 03) é o
// menu sem a barra de apps ao lado, que já começa só com os ícones (o seletor de empresa mora no cabeçalho). Recolhido,
// cada item mostra o nome num balão ao passar o mouse ou ao receber o foco. Nos dois, em tela estreita o menu recolhe
// sozinho. Sem nenhum dos dois, é a estrutura original, intocada.

import { PanelLeftClose, PanelLeftOpen } from 'lucide-react';
import { NavLink } from 'react-router';
import { Badge } from '@/components/ui/badge';
import { Tooltip, TooltipProvider } from '@/components/ui/tooltip';
import { navItem, selectionHover, selectionItem } from '@/components/ui/selection';
import { cn } from '@/lib/cn';
import { appPath, visibleNav, type AppDef } from './apps';
import { CompanySwitcher } from './CompanySwitcher';
import {
  setHeaderSidebarExpanded,
  setSidebarCollapsed,
  useHeaderSidebarExpanded,
  useNarrowScreen,
  useSidebarCollapsed,
} from './navigationLayout';
import { hasCompanyChoice, useWorkspace } from './workspace';

/** Some quando o menu recolhe, no mesmo tempo da largura (sem deslocar os ícones). */
const fade = (compact: boolean) => cn('whitespace-nowrap transition-opacity duration-200', compact && 'opacity-0');

export function AppSidebar({ app, collapsible, standalone }: { app: AppDef; collapsible?: boolean; standalone?: boolean }) {
  const { me, company, role } = useWorkspace();
  const nav = visibleNav(app, role);
  const collapsible02 = useSidebarCollapsed();
  const expanded03 = useHeaderSidebarExpanded();
  const narrow = useNarrowScreen();
  const canCollapse = !!(collapsible || standalone);
  const collapsed = standalone ? !expanded03 : collapsible02;
  const compact = canCollapse && (collapsed || narrow);
  const toggle = () => (standalone ? setHeaderSidebarExpanded(collapsed) : setSidebarCollapsed(!collapsed));

  return (
    // Flutuante como a barra de apps: 8px em cima e embaixo; à esquerda, o respiro já vem da barra (ou do ml-2 quando
    // ela não existe).
    <aside
      aria-label={`Menu de ${app.label}`}
      className={cn(
        'flex shrink-0 flex-col overflow-hidden bg-surface',
        // Layout 03: sem caixa, encostada, no mesmo tom do cabeçalho (o "L" em volta do conteúdo). Nos outros, flutua.
        !standalone && 'my-2 rounded-card border border-border shadow-xs',
        canCollapse ? cn('transition-[width] duration-200 ease-out', compact ? 'w-14' : 'w-60') : 'w-60',
      )}
    >
      {!standalone && (app.kind === 'platform' || hasCompanyChoice(me)) && (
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

      <TooltipProvider>
      <ul className="flex flex-col gap-0.5 px-2">
        {nav.length === 0 && <li className={cn('px-2 text-sm text-muted', compact && 'hidden')}>{app.description}</li>}
        {nav.map((item) => {
          const Icon = item.icon;
          const label = item.soon ? `${item.label} (em breve)` : item.label;
          if (item.soon) {
            return (
              <Tooltip key={item.path} disabled={!compact} content={<SoonLabel label={item.label} />}>
                <li
                  tabIndex={compact ? 0 : undefined}
                  aria-label={compact ? label : undefined}
                  aria-disabled
                  className={cn(selectionItem, 'gap-2.5 text-muted/60')}
                >
                  <Icon className="size-4 shrink-0" />
                  <span className={fade(compact)}>{item.label}</span>
                  <Badge className={cn('ml-auto whitespace-nowrap', fade(compact))}>em breve</Badge>
                </li>
              </Tooltip>
            );
          }
          return (
            // O balão fica no <li>, não no link: o Slot do Radix estragaria o className em função do NavLink. O foco do
            // link sobe até o <li>, então o balão também abre pelo teclado.
            <Tooltip key={item.path} disabled={!compact} content={item.label}>
              <li>
                <NavLink
                  to={appPath(app, company?.companyId ?? null, item.path)}
                  end
                  aria-label={compact ? label : undefined}
                  className={({ isActive }) => navItem(isActive, 'gap-2.5')}
                >
                  <Icon className="size-4 shrink-0" />
                  <span className={fade(compact)}>{item.label}</span>
                </NavLink>
              </li>
            </Tooltip>
          );
        })}
      </ul>

      {/* Recolher/expandir (layouts 02 e 03). Em tela estreita o menu já fica recolhido e o botão sai. */}
      {canCollapse && !narrow && (
        <div className="mt-auto p-2">
          <Tooltip disabled={!compact} content="Expandir menu">
            <button
              type="button"
              onClick={toggle}
              aria-expanded={!collapsed}
              aria-label={collapsed ? 'Expandir menu' : 'Recolher menu'}
              className={cn(selectionItem, selectionHover, 'w-full gap-2.5 text-muted hover:text-text')}
            >
              {collapsed ? <PanelLeftOpen className="size-4 shrink-0" /> : <PanelLeftClose className="size-4 shrink-0" />}
              <span className={fade(compact)}>Recolher menu</span>
            </button>
          </Tooltip>
        </div>
      )}
      </TooltipProvider>
    </aside>
  );
}

function SoonLabel({ label }: { label: string }) {
  return (
    <>
      <span>{label}</span>
      <Badge className="whitespace-nowrap">em breve</Badge>
    </>
  );
}
