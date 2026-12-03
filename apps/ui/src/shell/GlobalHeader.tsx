// Layout 03 do laboratório: a navegação global do Arktall sobe para um cabeçalho horizontal e a lateral fica só para o
// app aberto (AppSidebar standalone). Separação clara: em cima, a plataforma (logo, núcleo, apps, conta); ao lado, o app.
// Flutua como a barra de apps (8px de respiro, mesma borda, mesma sombra). Em tela menor, os nomes dão lugar aos ícones.
// Como a lateral fica só com ícones, o contexto que ela mostrava sobe para cá: a empresa (com o papel) ao lado do logo e
// o nome do app aberto na pílula das Aplicações.

import { Check, ChevronDown, LayoutGrid } from 'lucide-react';
import { Link, useNavigate } from 'react-router';
import { ArktallMark } from '@/components/ArktallMark';
import { Badge } from '@/components/ui/badge';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { navItem } from '@/components/ui/selection';
import type { AppDef } from './apps';
import { CompanySwitcher } from './CompanySwitcher';
import { useGlobalApps } from './globalApps';
import { QuickActions } from './QuickActions';
import { UserMenu } from './UserMenu';
import { hasCompanyChoice, useWorkspace } from './workspace';

const item = (active: boolean) => navItem(active, 'h-9 shrink-0 gap-2 px-3.5 max-md:px-2.5');

export function GlobalHeader({ activeAppId }: { activeAppId: string | null }) {
  const { core, modules, platform, pathOf } = useGlobalApps();
  const navigate = useNavigate();
  const activeModule = modules.find((a) => a.id === activeAppId);

  const link = (app: AppDef) => {
    const Icon = app.icon;
    const active = app.id === activeAppId;
    return (
      <Link
        key={app.id}
        to={pathOf(app)}
        title={app.label}
        aria-current={active ? 'page' : undefined}
        className={item(active)}
      >
        <Icon className="size-4 shrink-0" />
        <span className="hidden whitespace-nowrap lg:inline">{app.label}</span>
      </Link>
    );
  };

  return (
    <header className="mx-2 mt-2 flex h-14 shrink-0 items-center gap-1 rounded-card border border-border bg-rail px-2.5 shadow-xs animate-[fade-in_150ms_ease-out]">
      <Link to="/" aria-label="Arktall" className="mr-2 flex shrink-0 items-center gap-2.5 rounded-menu px-1.5 text-rail-strong max-md:mr-0">
        <ArktallMark className="size-7" />
        {/* Nome como no logo: ARKTALL e, embaixo, SOFTWARE alinhado à direita (mesmas proporções da barra de apps). */}
        <span className="hidden w-24 flex-col items-end gap-[3px] lg:flex">
          <img src="/brand/arktall-nome-branco.png" alt="" className="logo-adapt w-full" />
          <img src="/brand/arktall-software-branco.png" alt="" className="logo-adapt w-[50.5%]" />
        </span>
      </Link>
      <span aria-hidden className="mr-2 h-6 w-px shrink-0 bg-border max-md:hidden" />
      {/* Só para quem tem mais de uma empresa (o próprio seletor decide); some fora de empresa (Painel, área pessoal). */}
      <CompanySwitcherSlot appId={activeAppId ?? 'inicio'} />

      <nav aria-label="Apps" className="flex min-w-0 items-center gap-1 overflow-x-auto [scrollbar-width:none]">
        {core.map(link)}

        {modules.length > 0 && (
          <DropdownMenu>
            <DropdownMenuTrigger title={activeModule ? `${activeModule.label} · trocar de aplicação` : 'Aplicações'} className={item(!!activeModule)}>
              {activeModule ? <activeModule.icon className="size-4 shrink-0" /> : <LayoutGrid className="size-4 shrink-0" />}
              <span className="hidden whitespace-nowrap lg:inline">{activeModule?.label ?? 'Aplicações'}</span>
              <ChevronDown className="size-3.5 shrink-0 opacity-70" />
            </DropdownMenuTrigger>
            <DropdownMenuContent align="start" className="w-72">
              <DropdownMenuLabel>Aplicações</DropdownMenuLabel>
              {modules.map((app) => {
                const Icon = app.icon;
                const soon = app.status === 'soon';
                return (
                  <DropdownMenuItem key={app.id} disabled={soon} onSelect={() => navigate(pathOf(app))} className="items-start py-2">
                    <Icon className="mt-0.5 size-4 shrink-0" />
                    <span className="min-w-0">
                      <span className="block font-medium">{app.label}</span>
                      <span className="block text-xs text-muted">{app.description}</span>
                    </span>
                    {soon && <Badge className="ml-auto whitespace-nowrap">em breve</Badge>}
                    {app.id === activeAppId && <Check className="ml-auto size-4 shrink-0" />}
                  </DropdownMenuItem>
                );
              })}
            </DropdownMenuContent>
          </DropdownMenu>
        )}
      </nav>

      <div className="flex-1" />

      <div className="flex shrink-0 items-center gap-1.5">
        {platform.map(link)}
        <QuickActions clock="wide" className="shadow-none" />
        <UserMenu variant="header" />
      </div>
    </header>
  );
}

/** Seletor de empresa com a divisória à direita; nada quando não há o que escolher. */
function CompanySwitcherSlot({ appId }: { appId: string }) {
  const { me, company } = useWorkspace();
  if (!company || !hasCompanyChoice(me)) return null;
  return (
    <>
      <div className="mr-1 min-w-0 shrink max-md:hidden">
        <CompanySwitcher appId={appId} compact withRole />
      </div>
      <span aria-hidden className="mr-2 h-6 w-px shrink-0 bg-border max-md:hidden" />
    </>
  );
}
