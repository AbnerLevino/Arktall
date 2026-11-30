// Consultas e ações da admissão (TanStack Query). As telas usam estes hooks; nunca chamam fetch direto.

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiBlob, apiGet, apiSend, apiUpload } from '@/api/client';
import type {
  AcceptedInvite,
  AdmissionDetail,
  AdmissionHome,
  AdmissionStatus,
  AdmissionSummary,
  InvitePreview,
  RecordView,
  StartAdmissionRequest,
  StartedResponse,
} from './types';

const base = (companyId: string) => `/api/companies/${companyId}/admissions`;
const mine = (companyId: string) => `/api/companies/${companyId}/my-admission`;

export const useAdmissions = (companyId: string, status?: AdmissionStatus) =>
  useQuery({
    queryKey: ['admissions', companyId, status ?? 'all'],
    queryFn: () => apiGet<AdmissionSummary[]>(`${base(companyId)}${status ? `?status=${status}` : ''}`),
  });

export const useAdmission = (companyId: string, admissionId: string) =>
  useQuery({
    queryKey: ['admission', companyId, admissionId],
    queryFn: () => apiGet<AdmissionDetail>(`${base(companyId)}/${admissionId}`),
  });

export const useAdmissionRecord = (companyId: string, admissionId: string, enabled: boolean) =>
  useQuery({
    queryKey: ['admission-record', companyId, admissionId],
    queryFn: () => apiGet<RecordView>(`${base(companyId)}/${admissionId}/record`),
    enabled,
  });

export const useAdmissionHome = (companyId: string, enabled: boolean) =>
  useQuery({
    queryKey: ['admission-home', companyId],
    queryFn: () => apiGet<AdmissionHome>(`/api/companies/${companyId}/home/admissions`),
    enabled,
  });

export const useMyAdmission = (companyId: string) =>
  useQuery({ queryKey: ['my-admission', companyId], queryFn: () => apiGet<AdmissionDetail>(mine(companyId)) });

export const useMyRecord = (companyId: string) =>
  useQuery({ queryKey: ['my-record', companyId], queryFn: () => apiGet<RecordView>(`${mine(companyId)}/record`) });

/** Ações do RH sobre uma admissão: cada uma devolve o detalhe atualizado, que vira o cache. */
export function useAdmissionActions(companyId: string, admissionId: string) {
  const qc = useQueryClient();
  const set = (d: AdmissionDetail) => {
    qc.setQueryData(['admission', companyId, admissionId], d);
    qc.invalidateQueries({ queryKey: ['admissions', companyId] });
    qc.invalidateQueries({ queryKey: ['admission-home', companyId] });
  };
  const url = `${base(companyId)}/${admissionId}`;
  const post = (path: string, body?: unknown) => apiSend<AdmissionDetail>('POST', `${url}${path}`, body);
  return {
    approve: useMutation({ mutationFn: (itemId: string) => post(`/items/${itemId}/approve`), onSuccess: set }),
    returnItem: useMutation({
      mutationFn: (v: { itemId: string; text: string }) => post(`/items/${v.itemId}/return`, { text: v.text }),
      onSuccess: set,
    }),
    waive: useMutation({
      mutationFn: (v: { itemId: string; text: string }) => post(`/items/${v.itemId}/waive`, { text: v.text }),
      onSuccess: set,
    }),
    generate: useMutation({
      mutationFn: (v: { itemIds?: string[]; equipmentDescription?: string }) => post('/documents/generate', v),
      onSuccess: set,
    }),
    uploadSigned: useMutation({
      mutationFn: (v: { itemId: string; file: File }) =>
        apiUpload<AdmissionDetail>(`${url}/items/${v.itemId}/files`, v.file, v.file.name),
      onSuccess: set,
    }),
    reissueInvite: useMutation({
      mutationFn: () => apiSend<StartedResponse>('POST', `${url}/invite`),
      onSuccess: (r) => set(r.admission),
    }),
    exportPackage: useMutation({
      mutationFn: (includeSensitive: boolean) => apiBlob('POST', `${url}/export?includeSensitive=${includeSensitive}`),
      onSuccess: () => qc.invalidateQueries({ queryKey: ['admission', companyId, admissionId] }),
    }),
    reopen: useMutation({ mutationFn: (text: string) => post('/reopen', { text }), onSuccess: set }),
    conclude: useMutation({ mutationFn: () => post('/conclude'), onSuccess: set }),
    cancel: useMutation({ mutationFn: (text: string) => post('/cancel', { text }), onSuccess: set }),
  };
}

export function useStartAdmission(companyId: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: StartAdmissionRequest) => apiSend<StartedResponse>('POST', base(companyId), body),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['admissions', companyId] }),
  });
}

/** Ações do admitido na própria admissão. */
export function useMyAdmissionActions(companyId: string) {
  const qc = useQueryClient();
  const set = (d: AdmissionDetail) => {
    qc.setQueryData(['my-admission', companyId], d);
    qc.invalidateQueries({ queryKey: ['my-record', companyId] });
  };
  return {
    saveForm: useMutation({
      mutationFn: (v: { itemId: string; body: unknown }) =>
        apiSend<AdmissionDetail>('PUT', `${mine(companyId)}/items/${v.itemId}/form`, v.body),
      onSuccess: set,
    }),
    upload: useMutation({
      mutationFn: (v: { itemId: string; file: File }) =>
        apiUpload<AdmissionDetail>(`${mine(companyId)}/items/${v.itemId}/files`, v.file, v.file.name),
      onSuccess: set,
    }),
    acknowledge: useMutation({
      mutationFn: (itemId: string) => apiSend<AdmissionDetail>('POST', `${mine(companyId)}/items/${itemId}/acknowledge`),
      onSuccess: set,
    }),
    submit: useMutation({
      mutationFn: () => apiSend<AdmissionDetail>('POST', `${mine(companyId)}/submit`),
      onSuccess: set,
    }),
  };
}

export const useInvitePreview = (token: string) =>
  useQuery({
    queryKey: ['invite-preview', token],
    queryFn: () => apiSend<InvitePreview>('POST', '/api/invites/preview', { token }),
    retry: false,
  });

export function useAcceptInvite() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (token: string) => apiSend<AcceptedInvite>('POST', '/api/invites/accept', { token }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['me'] }),
  });
}

/** Download autorizado de um arquivo (o servidor audita). */
export const downloadFile = (companyId: string, fileId: string) => apiBlob('GET', `/api/companies/${companyId}/files/${fileId}`);
