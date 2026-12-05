import { HrSettingsPage } from '@/features/admission/settings/HrSettingsPage';
import { createBrowserRouter, Navigate } from 'react-router';
import { AdmissionCrumb } from '@/features/admission/AdmissionCrumb';
import { AdmissionDetailPage } from '@/features/admission/AdmissionDetailPage';
import { AdmissionsPage } from '@/features/admission/AdmissionsPage';
import { NewAdmissionPage } from '@/features/admission/NewAdmissionPage';
import { WelcomePage } from '@/features/admission/admittee/WelcomePage';
import { LoginPage } from '@/features/auth/LoginPage';
import { LoginReturnPage } from '@/features/auth/LoginReturnPage';
import { HomePage } from '@/features/home/HomePage';
import { InvitePage } from '@/features/invite/InvitePage';
import { HrOverviewPage } from '@/features/hr/HrOverviewPage';
import { CompanyPage } from '@/features/organization/CompanyPage';
import { DepartmentsPage } from '@/features/organization/DepartmentsPage';
import { PeoplePage } from '@/features/organization/PeoplePage';
import { CompaniesPage } from '@/features/painel/CompaniesPage';
import { PersonalPage } from '@/features/personal/PersonalPage';
import { AdmitteeLayout, CompanyLayout, PersonalLayout, PlatformLayout, RootRedirect } from '@/shell/layouts';
import type { RouteHandle } from '@/shell/routeHandle';

// Os segmentos de URL batem com os ids e caminhos do manifesto (shell/apps.ts).
export const router = createBrowserRouter([
  { path: '/', element: <RootRedirect /> },
  {
    path: '/c/:companyId',
    element: <CompanyLayout />,
    children: [
      { index: true, element: <Navigate to="inicio" replace /> },
      { path: 'inicio', element: <HomePage /> },
      { path: 'organizacao', element: <Navigate to="departamentos" replace /> },
      { path: 'organizacao/pessoas', element: <PeoplePage /> },
      { path: 'organizacao/departamentos', element: <DepartmentsPage /> },
      { path: 'organizacao/empresa', element: <CompanyPage /> },
      { path: 'rh', element: <HrOverviewPage /> },
      { path: 'rh/admissoes', element: <AdmissionsPage /> },
      { path: 'rh/configuracoes', element: <HrSettingsPage /> },
      { path: 'rh/admissoes/nova', element: <NewAdmissionPage />, handle: { crumb: 'Nova admissão' } satisfies RouteHandle },
      {
        path: 'rh/admissoes/:admissionId',
        element: <AdmissionDetailPage />,
        handle: { wide: true, crumb: AdmissionCrumb } satisfies RouteHandle,
      },
    ],
  },
  // O admitido (ainda candidato) não entra na casca da área de trabalho: tem a sua própria tela (§5.2).
  {
    path: '/c/:companyId/admissao',
    element: <AdmitteeLayout />,
    children: [{ index: true, element: <WelcomePage /> }],
  },
  { path: '/convite/:token', element: <InvitePage /> },
  { path: '/entrar', element: <LoginPage /> },
  { path: '/entrar/retorno', element: <LoginReturnPage /> },
  {
    path: '/painel',
    element: <PlatformLayout />,
    children: [{ index: true, element: <CompaniesPage /> }],
  },
  {
    path: '/pessoal',
    element: <PersonalLayout />,
    children: [{ index: true, element: <PersonalPage /> }],
  },
  { path: '*', element: <Navigate to="/" replace /> },
]);
