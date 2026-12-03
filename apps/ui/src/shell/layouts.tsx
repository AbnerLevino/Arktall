// Layouts de rota: decidem em que contexto a pessoa está (empresa, Painel, área pessoal) e montam a casca.

import { Loader2 } from 'lucide-react';
import { useEffect, type ReactNode } from 'react';
import { Navigate, Outlet, useLocation, useParams } from 'react-router';
import { cn } from '@/lib/cn';
import { ApiError } from '@/api/client';
import { MOCKS_ENABLED } from '@/api/mode';
import { useMe } from '@/api/queries';
import { loginPath } from '@/features/auth/loginPath';
import type { MeResponse } from '@/api/types';
import { companyApps, platformApps, visibleNav, type AppDef } from './apps';
import { AppRail } from './AppRail';
import { AppSidebar } from './AppSidebar';
import { AppTabs } from './AppTabs';
import { ContextTrail } from './ContextTrail';
import { GlobalHeader } from './GlobalHeader';
import { useNavLayout } from './navigationLayout';
import { QuickActions } from './QuickActions';
import { useRouteHandle } from './routeHandle';
import { lastCompany, rememberCompany, WorkspaceContext, type Workspace } from './workspace';

function FullScreen({ children }: { children: ReactNode }) {
  return <div className="flex h-full items-center justify-center p-6 text-sm text-muted">{children}</div>;
}

/** Carrega o GET /api/me antes de qualquer tela logada. */
function WithMe({ children }: { children: (me: MeResponse) => ReactNode }) {
  const { data: me, isPending, isError, error } = useMe();
  const location = useLocation();
  if (isPending)
    return (
      <FullScreen>
        <Loader2 className="mr-2 size-4 animate-spin" /> Abrindo o Arktall…
      </FullScreen>
    );
  // Modo real sem sessão (ou com sessão encerrada): login, voltando depois para esta mesma tela.
  if (isError && !MOCKS_ENABLED && error instanceof ApiError && error.status === 401)
    return <Navigate to={loginPath(location.pathname + location.search)} replace />;
  if (isError) return <FullScreen>Não foi possível carregar sua conta: {error.message}</FullScreen>;
  return <>{children(me)}</>;
}

/**
 * Casca das telas logadas. O layout ativo do laboratório (navigationLayout.ts) decide onde ficam a navegação global
 * (barra de apps ou cabeçalho) e a do app (menu lateral, recolhível, abas ou trilha).
 *
 * A árvore é a mesma em todos os layouts: cada peça ocupa sempre a mesma posição (presente ou `null`) e o <Outlet />
 * nunca muda de pai. Assim o React não remonta a tela ao trocar de layout — formulário preenchido, filtro escolhido e
 * consultas continuam como estavam. Não reordene esses filhos nem troque o tipo dos elementos em volta do Outlet.
 */
function Shell({ workspace, app }: { workspace: Workspace; app: AppDef | null }) {
  // Tela larga (rota com handle { wide: true }, ex.: detalhe da admissão — DEC-RH-74): o conteúdo usa a largura toda e
  // a pílula fica por cima, no canto; o cabeçalho da tela é curto e não chega até ela.
  const { wide } = useRouteHandle();
  const layout = useNavLayout();
  const header = layout.global === 'header';
  const activeAppId = app?.id ?? null;
  // Layout 03: lateral só quando o app tem o que navegar (no Início ela ficava vazia, só moldura).
  const appNav = app && !(header && visibleNav(app, workspace.role).length < 2) ? layout.app : null;
  // Layouts novos: abaixo de xl a pílula sobe para cima do conteúdo em vez de espremê-lo ao lado (a estrutura atual,
  // referência do laboratório, fica como era).
  const adaptive = layout.id !== 'original';
  return (
    <WorkspaceContext.Provider value={workspace}>
      <div className="flex h-full flex-col">
        {header ? <GlobalHeader activeAppId={activeAppId} /> : null}
        {/* Layout 03: cabeçalho e lateral formam um "L" na surface; o conteúdo (bg) faz a curva no canto de dentro, onde o
            "L" dobra. Sem lateral (Início) não há dobra, e o topo fica reto. */}
        <div className={cn('flex min-h-0 flex-1', header && 'bg-surface')}>
          {header ? null : <AppRail activeAppId={activeAppId} />}
          {app && (appNav === 'sidebar' || appNav === 'collapsible') ? (
            <AppSidebar app={app} collapsible={appNav === 'collapsible'} standalone={header} />
          ) : null}
          <main className={cn('min-w-0 flex-1 overflow-y-auto', header && 'bg-bg', header && appNav && 'rounded-tl-[20px]')}>
            {/* Conteúdo e pílula lado a lado: a pílula fica na linha do título da tela, à direita, e o conteúdo encolhe
                antes de passar por baixo dela. pt-1 no conteúdo centraliza o título (linha de 32px) nos 40px da pílula.
                No layout com cabeçalho global, a pílula mora no cabeçalho. */}
            <div
              className={cn(
                'flex items-start gap-6 pb-8 pl-8 pr-6 pt-4',
                wide && 'relative',
                adaptive && 'max-xl:flex-col-reverse max-xl:items-stretch max-xl:gap-4 max-md:pl-4 max-md:pr-4',
              )}
            >
              {/* Layout 03: sem a pílula ao lado, a coluna fica centralizada (antes sobrava um vazio à direita). */}
              <div className={cn('min-w-0 flex-1 pt-1', !wide && (header ? 'mx-auto max-w-6xl' : 'max-w-5xl'))}>
                {/* Abas e trilha ficam na linha da pílula (pt-1 desfeito); em tela larga, param antes dela. */}
                {app && appNav === 'tabs' ? <AppTabs app={app} className={cn('-mt-1', wide && !header && pillGap)} /> : null}
                {app && appNav === 'trail' ? <ContextTrail app={app} className={cn('-mt-1', wide && !header && pillGap)} /> : null}
                <Outlet />
              </div>
              {header ? null : (
                <QuickActions
                  className={cn(
                    'ml-auto shrink-0',
                    wide && 'absolute right-6 top-4',
                    adaptive && 'max-xl:static max-xl:self-end max-md:self-stretch max-md:overflow-x-auto',
                  )}
                />
              )}
            </div>
          </main>
        </div>
      </div>
    </WorkspaceContext.Provider>
  );
}

/** Espaço da pílula (posição absoluta nas telas largas), para as abas e a trilha não passarem por baixo dela. */
const pillGap = 'xl:mr-[22rem]';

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
