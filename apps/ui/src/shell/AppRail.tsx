// Barra de apps: o seletor único com todos os apps do Arktall.
// De cima para baixo: núcleo (sempre ligado), módulos, e no rodapé o Painel Arktall e a conta.
// Em repouso mostra só ícones; com o mouse (ou o foco do teclado) cresce por cima da navegação e mostra os nomes.

import { Link } from 'react-router';
import { ArktallMark } from '@/components/ArktallMark';
import { cn } from '@/lib/cn';
import { appPath, companyApps, platformApps, type AppDef } from './apps';
import { lastCompany, useWorkspace } from './workspace';
import { railHover, railLabel } from './rail';
import { UserMenu } from './UserMenu';

export function AppRail({ activeAppId }: { activeAppId: string | null }) {
  const { me, company, role } = useWorkspace();
  // Fora de uma empresa (ex.: no Painel), os apps de empresa abrem na última empresa usada.
  const target = company ?? lastCompany(me);
  const targetRole = company ? role : (target?.role ?? null);
  const inCompany = target ? companyApps(targetRole) : [];
  const core = inCompany.filter((a) => a.kind === 'core');
  const modules = inCompany.filter((a) => a.kind === 'module');
  const platform = platformApps(me);

  const item = (app: AppDef) => (
    <RailItem key={app.id} app={app} active={app.id === activeAppId} to={appPath(app, target?.companyId ?? null)} />
  );

  return (
    // Barra flutuante: 8px de respiro em cima, embaixo e à esquerda. O espaço reservado é a barra fechada + respiros;
    // aberta, ela cresce por cima da tela em vez de empurrá-la.
    <div className="relative w-20 shrink-0">
      <nav
        aria-label="Apps"
        className="peer/rail group/rail absolute bottom-2 left-2 top-2 z-40 flex w-16 flex-col gap-1 overflow-hidden rounded-card border border-border bg-rail px-2.5 py-3 shadow-lg shadow-shade/30 transition-[width,box-shadow] duration-200 ease-out hover:w-56 hover:shadow-2xl hover:shadow-shade/50 focus-within:w-56 focus-within:shadow-2xl focus-within:shadow-shade/50"
      >
        {/* Fechada: só o símbolo. Aberta: símbolo + nome com a fonte do logo (public/brand), como no logo original. */}
        <Link to="/" className="mb-3 flex items-center gap-3 rounded-menu text-rail-strong">
          <span className="flex size-11 shrink-0 items-center justify-center">
            <ArktallMark className="size-7" />
          </span>
          {/* Nome como no logo: ARKTALL e, embaixo, SOFTWARE alinhado à direita (proporções do logo de referência). */}
          <span className={cn(railLabel, 'flex w-28 flex-col items-end gap-[3px]')}>
            <img src="/brand/arktall-nome-branco.png" alt="Arktall Software" className="logo-adapt w-full" />
            <img src="/brand/arktall-software-branco.png" alt="" className="logo-adapt w-[50.5%]" />
          </span>
        </Link>

        {core.map(item)}

        {modules.length > 0 && (
          <div className="my-2 flex h-4 items-center gap-2 px-1">
            <span className="h-px w-9 shrink-0 bg-rail-hover" />
            <span className={cn(railLabel, 'text-[10px] font-medium uppercase tracking-wider text-rail-fg/70')}>Apps</span>
          </div>
        )}
        {modules.map(item)}

        <div className="flex-1" />
        {platform.map(item)}
        <UserMenu />
      </nav>
      {/* Fundo desfocado enquanto a barra está aberta; entra e sai no mesmo tempo da barra. */}
      <div
        aria-hidden="true"
        className="pointer-events-none fixed inset-0 z-30 bg-rail/10 opacity-0 backdrop-blur-md transition-opacity duration-200 ease-out peer-hover/rail:opacity-100 peer-focus-within/rail:opacity-100"
      />
    </div>
  );
}

function RailItem({ app, active, to }: { app: AppDef; active: boolean; to: string }) {
  const Icon = app.icon;
  const soon = app.status === 'soon';
  const classes = cn(
    'group/item flex h-11 items-center gap-3 rounded-menu text-sm',
    active ? 'bg-select-active text-select-fg ring-1 ring-inset ring-brand/40 shadow-md shadow-shade/30 [&_svg]:text-brand-light' : cn('text-rail-fg', !soon && railHover),
    soon && 'cursor-not-allowed opacity-40',
  );
  const content = (
    <>
      <span className="flex size-11 shrink-0 items-center justify-center">
        <Icon className={cn('size-5 transition-transform duration-150', !soon && 'group-hover/item:scale-110')} />
      </span>
      <span className={cn(railLabel, 'font-medium')}>
        {app.label}
        {soon && <span className="ml-1.5 text-xs font-normal opacity-80">em breve</span>}
      </span>
    </>
  );

  return soon ? (
    <span className={classes} aria-disabled="true" aria-label={`${app.label} (em breve)`}>
      {content}
    </span>
  ) : (
    <Link to={to} className={classes} aria-current={active ? 'page' : undefined}>
      {content}
    </Link>
  );
}
