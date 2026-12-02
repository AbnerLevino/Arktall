// Barra de apps: o seletor único com todos os apps do Arktall.
// De cima para baixo: núcleo (sempre ligado), módulos, e no rodapé o Painel Arktall e a conta.
// Em repouso mostra só ícones; com o mouse (ou o foco do teclado) cresce por cima da navegação e mostra os nomes.

import { Link } from 'react-router';
import { ArktallMark } from '@/components/ArktallMark';
import { selectionActive } from '@/components/ui/selection';
import { cn } from '@/lib/cn';
import type { AppDef } from './apps';
import { useGlobalApps } from './globalApps';
import { railHover, railLabel } from './rail';
import { UserMenu } from './UserMenu';

export function AppRail({ activeAppId }: { activeAppId: string | null }) {
  const { core, modules, platform, pathOf } = useGlobalApps();

  const item = (app: AppDef) => <RailItem key={app.id} app={app} active={app.id === activeAppId} to={pathOf(app)} />;

  return (
    // Barra flutuante: 8px de respiro em cima, embaixo e à esquerda. O espaço reservado é a barra fechada + respiro;
    // aberta, ela cresce por cima da tela em vez de empurrá-la. Medidas na escala do resto da casca (itens de 40px,
    // ícones de 18px): a barra só troca de app, não deve pesar mais que a tela. O logo fica na linha da pílula.
    <div className="relative w-16 shrink-0">
      <nav
        aria-label="Apps"
        className="peer/rail group/rail absolute bottom-2 left-2 top-2 z-40 flex w-14 flex-col gap-1 overflow-hidden rounded-card border border-border bg-rail px-[7px] py-2 shadow-xs transition-[width,box-shadow] duration-200 ease-out hover:w-56 hover:shadow-md hover:shadow-shade/15 focus-within:w-56 focus-within:shadow-md focus-within:shadow-shade/15"
      >
        {/* Fechada: só o símbolo. Aberta: símbolo + nome com a fonte do logo (public/brand), como no logo original. */}
        <Link to="/" className="mb-2 flex items-center gap-3 rounded-menu text-rail-strong">
          <span className="flex size-10 shrink-0 items-center justify-center">
            <ArktallMark className="size-6" />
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
            <span className="h-px w-8 shrink-0 bg-rail-hover" />
            <span className={cn(railLabel, 'text-[10px] font-medium uppercase tracking-wider text-rail-fg/70')}>Apps</span>
          </div>
        )}
        {modules.map(item)}

        <div className="flex-1" />
        {platform.map(item)}
        <UserMenu />
      </nav>
      {/* Véu leve com desfoque pequeno enquanto a barra está aberta; entra e sai no mesmo tempo da barra. */}
      <div
        aria-hidden="true"
        className="pointer-events-none fixed inset-0 z-30 bg-shade/10 opacity-0 backdrop-blur-[2px] transition-opacity duration-200 ease-out peer-hover/rail:opacity-100 peer-focus-within/rail:opacity-100"
      />
    </div>
  );
}

function RailItem({ app, active, to }: { app: AppDef; active: boolean; to: string }) {
  const Icon = app.icon;
  const soon = app.status === 'soon';
  const classes = cn(
    'group/item flex h-10 items-center gap-3 rounded-select text-item',
    active ? cn(selectionActive, 'shadow-xs') : cn('text-rail-fg', !soon && railHover),
    soon && 'cursor-not-allowed opacity-40',
  );
  const content = (
    <>
      <span className="flex size-10 shrink-0 items-center justify-center">
        <Icon className={cn('size-[18px] transition-transform duration-150', !soon && 'group-hover/item:scale-110')} />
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
