// Layout 01 do laboratório: o menu do app vira abas horizontais no topo do conteúdo.
// Abas sublinhadas, de propósito diferentes das pílulas de filtro das telas (ex.: estados em Admissões): aba troca de
// página, filtro só recorta a lista. Abaixo, a empresa fica à esquerda, já que não há menu lateral para mostrá-la.

import { Link, useLocation } from 'react-router';
import { cn } from '@/lib/cn';
import { activeNavItem, appPath, visibleNav, type AppDef } from './apps';
import { CompanySwitcher } from './CompanySwitcher';
import { hasCompanyChoice, useWorkspace } from './workspace';

const tab =
  'relative flex h-10 shrink-0 items-center gap-2 px-3 text-item font-medium outline-none transition-colors focus-visible:ring-2 focus-visible:ring-brand rounded-t-menu';

export function AppTabs({ app, className }: { app: AppDef; className?: string }) {
  const { me, company, role } = useWorkspace();
  const { pathname } = useLocation();
  const nav = visibleNav(app, role);
  const active = activeNavItem(app, pathname);

  return (
    <div className={cn('mb-6 flex min-w-0 items-center gap-3 border-b border-border animate-[fade-in_150ms_ease-out]', className)}>
      {company && hasCompanyChoice(me) && (
        <>
          <div className="shrink-0 pb-0.5">
            <CompanySwitcher appId={app.id} compact />
          </div>
          <span aria-hidden className="h-5 w-px shrink-0 bg-border" />
        </>
      )}
      <nav aria-label={`Menu de ${app.label}`} className="-mb-px flex min-w-0 overflow-x-auto">
        {nav.length === 0 && (
          <span className={cn(tab, 'text-text after:absolute after:inset-x-3 after:bottom-0 after:h-0.5 after:rounded-full after:bg-brand')}>
            {app.label}
          </span>
        )}
        {nav.map((item) => {
          const Icon = item.icon;
          if (item.soon) {
            return (
              <span key={item.path} aria-disabled="true" className={cn(tab, 'cursor-not-allowed text-muted/60')}>
                <Icon className="size-4" />
                {item.label}
                <span className="text-[10px] font-normal">em breve</span>
              </span>
            );
          }
          const isActive = item === active;
          return (
            <Link
              key={item.path}
              to={appPath(app, company?.companyId ?? null, item.path)}
              aria-current={isActive ? 'page' : undefined}
              className={cn(
                tab,
                isActive
                  ? 'text-text after:absolute after:inset-x-3 after:bottom-0 after:h-0.5 after:rounded-full after:bg-brand [&_svg]:text-brand-light'
                  : 'text-muted hover:text-text',
              )}
            >
              <Icon className="size-4" />
              {item.label}
            </Link>
          );
        })}
      </nav>
    </div>
  );
}
