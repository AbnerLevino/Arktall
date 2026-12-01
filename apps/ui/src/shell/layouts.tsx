// Layouts de rota: decidem em que contexto a pessoa está (empresa, Painel, área pessoal) e montam a casca.

import { Loader2 } from 'lucide-react';
import { useEffect, type ReactNode } from 'react';
import { Navigate, Outlet, useLocation, useMatches, useParams } from 'react-router';
import { cn } from '@/lib/cn';
import { useMe } from '@/api/queries';
import type { MeResponse } from '@/api/types';
import { companyApps, platformApps, visibleNav, type AppDef } from './apps';
import { AppRail } from './AppRail';
import { AppSidebar } from './AppSidebar';
import { QuickActions } from './QuickActions';
import { lastCompany, rememberCompany, WorkspaceContext, type Workspace } from './workspace';

function FullScreen({ children }: { children: ReactNode }) {
  return <div className="flex h-full items-center justify-center p-6 text-sm text-muted">{children}</div>;
}

/** Carrega o GET /api/me antes de qualquer tela logada. */
function WithMe({ children }: { children: (me: MeResponse) => ReactNode }) {
  const { data: me, isPending, isError, error } = useMe();
  if (isPending)
    return (
      <FullScreen>
        <Loader2 className="mr-2 size-4 animate-spin" /> Abrindo o Arktall…
      </FullScreen>
    );
  if (isError) return <FullScreen>Não foi possível carregar sua conta: {error.message}</FullScreen>;
  return <>{children(me)}</>;
}

function Shell({ workspace, app }: { workspace: Workspace; app: AppDef | null }) {
  // Tela larga (rota com handle { wide: true }, ex.: detalhe da admissão — DEC-RH-74): o conteúdo usa a largura toda e
  // a pílula fica por cima, no canto; o cabeçalho da tela é curto e não chega até ela.
  const wide = useMatches().some((m) => (m.handle as { wide?: boolean } | undefined)?.wide);
  return (
    <WorkspaceContext.Provider value={workspace}>
      <div className="flex h-full">
        <AppRail activeAppId={app?.id ?? null} />
        {app && <AppSidebar app={app} />}
        <main className="min-w-0 flex-1 overflow-y-auto">
          {/* Conteúdo e pílula lado a lado: a pílula fica na linha do título da tela, à direita, e o conteúdo encolhe
              antes de passar por baixo dela. pt-1 no conteúdo centraliza o título (linha de 32px) nos 40px da pílula. */}
          <div className={cn('flex items-start gap-6 pb-8 pl-8 pr-6 pt-4', wide && 'relative')}>
            <div className={cn('min-w-0 flex-1 pt-1', !wide && 'max-w-5xl')}>
              <Outlet />
            </div>
            <QuickActions className={cn('ml-auto shrink-0', wide && 'absolute right-6 top-4')} />
          </div>
        </main>
      </div>
    </WorkspaceContext.Provider>
  );
}

/** "/" → para onde a pessoa vai depois de entrar (MVP-1 §6). */
export function RootRedirect() {
  return (
    <WithMe>
      {(me) => {
        const company = lastCompany(me);
        if (company?.membershipType === 'CANDIDATE') return <Navigate to={`/c/${company.companyId}/admissao`} replace />;
        if (company) return <Navigate to={`/c/${company.companyId}/inicio`} replace />;
        if (me.platformAdmin) return <Navigate to="/painel" replace />;
        return <Navigate to="/pessoal" replace />;
      }}
    </WithMe>
  );
}

export function CompanyLayout() {
  return <WithMe>{(me) => <CompanyShell me={me} />}</WithMe>;
}

function CompanyShell({ me }: { me: MeResponse }) {
  const { companyId } = useParams();
  const { pathname } = useLocation();
  const company = me.companies.find((c) => c.companyId === companyId) ?? null;

  useEffect(() => {
    if (company) rememberCompany(company.companyId);
  }, [company]);

  if (!company) return <Navigate to="/" replace />;
  // Candidato (admissão em andamento) não vê os apps da empresa: vai para a tela da própria admissão.
  if (company.membershipType === 'CANDIDATE') return <Navigate to={`/c/${company.companyId}/admissao`} replace />;

  const appId = pathname.split('/')[3];
  const app = companyApps(company.role).find((a) => a.id === appId);
  // App que a pessoa não pode ver nesta empresa (ex.: trocou para uma empresa onde é colaboradora): volta ao Início.
  if (!app || app.status !== 'ready') return <Navigate to={`/c/${company.companyId}/inicio`} replace />;
  // Página do app que o papel não vê (ex.: Pessoas para colaborador, aberta pelo endereço): volta à base do app.
  const page = app.nav.find((n) => n.path === (pathname.split('/')[4] ?? ''));
  if (page && !visibleNav(app, company.role).includes(page)) {
    return <Navigate to={`/c/${company.companyId}/${app.id}`} replace />;
  }

  return <Shell workspace={{ me, company, role: company.role }} app={app} />;
}

/** Tela do admitido: sem barra de apps, só a admissão dele (mobile first). */
export function AdmitteeLayout() {
  return <WithMe>{(me) => <AdmitteeShell me={me} />}</WithMe>;
}

function AdmitteeShell({ me }: { me: MeResponse }) {
  const { companyId } = useParams();
  const company = me.companies.find((c) => c.companyId === companyId) ?? null;
  if (!company) return <Navigate to="/" replace />;
  return (
    <WorkspaceContext.Provider value={{ me, company, role: company.role }}>
      <Outlet />
    </WorkspaceContext.Provider>
  );
}

export function PlatformLayout() {
  return (
    <WithMe>
      {(me) => {
        const painel = platformApps(me)[0];
        if (!painel) return <Navigate to="/" replace />;
        return <Shell workspace={{ me, company: null, role: null }} app={painel} />;
      }}
    </WithMe>
  );
}

export function PersonalLayout() {
  return <WithMe>{(me) => <Shell workspace={{ me, company: null, role: null }} app={null} />}</WithMe>;
}
