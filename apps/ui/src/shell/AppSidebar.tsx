// Navegação do app aberto. Muda a cada app; a barra de apps (AppRail) fica fixa.

import { NavLink } from 'react-router';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/cn';
import { appPath, visibleNav, type AppDef } from './apps';
import { CompanySwitcher } from './CompanySwitcher';
import { useWorkspace } from './workspace';

export function AppSidebar({ app }: { app: AppDef }) {
  const { company, role } = useWorkspace();
  const nav = visibleNav(app, role);

  return (
    // Flutuante como a barra de apps: 8px em cima e embaixo; à esquerda, o respiro já vem da barra.
    <aside className="my-2 flex w-60 shrink-0 flex-col overflow-hidden rounded-card border border-border bg-surface shadow-lg shadow-shade/30">
      <div className="border-b border-border p-2">
        {app.kind === 'platform' ? (
          <div className="px-2 py-1.5">
            <span className="block text-sm font-semibold">Arktall</span>
            <span className="block text-xs text-muted">Plataforma · fora de qualquer empresa</span>
          </div>
        ) : (
          <CompanySwitcher appId={app.id} />
        )}
      </div>

      <div className="px-4 pb-2 pt-5">
        <h2 className="text-xs font-semibold uppercase tracking-wider text-muted">{app.label}</h2>
      </div>

      <ul className="flex flex-col gap-0.5 px-2">
        {nav.length === 0 && <li className="px-2 text-sm text-muted">{app.description}</li>}
        {nav.map((item) => {
          const Icon = item.icon;
          if (item.soon) {
            return (
              <li key={item.path} className="flex items-center gap-2.5 rounded-full px-3 py-1.5 text-sm text-muted/60">
                <Icon className="size-4" />
                {item.label}
                <Badge className="ml-auto whitespace-nowrap">em breve</Badge>
              </li>
            );
          }
          return (
            <li key={item.path}>
              <NavLink
                to={appPath(app, company?.companyId ?? null, item.path)}
                end
                className={({ isActive }) =>
                  cn(
                    'flex items-center gap-2.5 rounded-full px-3 py-1.5 text-sm transition-colors',
                    isActive ? 'bg-select-active font-medium text-select-fg ring-1 ring-inset ring-brand/40 [&_svg]:text-brand-light' : 'text-text hover:bg-select-hover',
                  )
                }
              >
                <Icon className="size-4" />
                {item.label}
              </NavLink>
            </li>
          );
        })}
      </ul>
    </aside>
  );
}
