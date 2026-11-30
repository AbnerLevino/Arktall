// Consultas (TanStack Query). As telas usam estes hooks; nunca chamam fetch direto.

import { useQuery } from '@tanstack/react-query';
import { apiGet } from './client';
import type {
  CompanyResponse,
  DepartmentManagerResponse,
  DepartmentResponse,
  MeResponse,
  MemberResponse,
} from './types';

export const useMe = () => useQuery({ queryKey: ['me'], queryFn: () => apiGet<MeResponse>('/api/me') });

export const useCompany = (companyId: string) =>
  useQuery({
    queryKey: ['company', companyId],
    queryFn: () => apiGet<CompanyResponse>(`/api/companies/${companyId}`),
  });

export const useDepartments = (companyId: string, enabled = true) =>
  useQuery({
    queryKey: ['departments', companyId],
    queryFn: () => apiGet<DepartmentResponse[]>(`/api/companies/${companyId}/departments`),
    enabled,
  });

export const useDepartmentManagers = (companyId: string) =>
  useQuery({
    queryKey: ['department-managers', companyId],
    queryFn: () => apiGet<DepartmentManagerResponse[]>(`/api/companies/${companyId}/department-managers`),
  });

/** Só HR/ADMIN podem listar; para os outros papéis a consulta nem é feita. */
export const useMembers = (companyId: string, enabled: boolean) =>
  useQuery({
    queryKey: ['members', companyId],
    queryFn: () => apiGet<MemberResponse[]>(`/api/companies/${companyId}/memberships`),
    enabled,
  });

export const useCompanySearch = (q: string, enabled: boolean) =>
  useQuery({
    queryKey: ['company-search', q],
    queryFn: () => apiGet<CompanyResponse[]>(`/api/companies?q=${encodeURIComponent(q)}`),
    enabled,
  });
