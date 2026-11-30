import { createBrowserRouter, Navigate } from 'react-router';
import { HomePage } from '@/features/home/HomePage';
import { HrOverviewPage } from '@/features/hr/HrOverviewPage';
import { CompanyPage } from '@/features/organization/CompanyPage';
import { DepartmentsPage } from '@/features/organization/DepartmentsPage';
import { PeoplePage } from '@/features/organization/PeoplePage';
import { CompaniesPage } from '@/features/painel/CompaniesPage';
import { PersonalPage } from '@/features/personal/PersonalPage';
import { CompanyLayout, PersonalLayout, PlatformLayout, RootRedirect } from '@/shell/layouts';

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
    ],
  },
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
