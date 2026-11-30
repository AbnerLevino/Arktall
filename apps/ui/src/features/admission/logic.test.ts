import { describe, expect, it } from 'vitest';
import { blockingConclusion, currentDocument, isValidCpf, missingToSubmit, sectionProgress } from './logic';
import { whenLabel } from './labels';
import type { AdmissionDetail, AdmissionItem } from './types';

const item = (over: Partial<AdmissionItem>): AdmissionItem => ({
  id: Math.random().toString(36),
  code: 'X',
  label: 'Item',
  helpText: '',
  kind: 'FILE',
  formCode: null,
  required: true,
  status: 'PENDING',
  returnComment: null,
  waiveReason: null,
  submittedAt: null,
  reviewedAt: null,
  acknowledgedAt: null,
  documents: [],
  ...over,
});

const detail = (items: AdmissionItem[]) => ({ sections: [{ section: 'DOCUMENTS', items }] }) as unknown as AdmissionDetail;

describe('regras de tela da admissão', () => {
  it('enviar exige os obrigatórios do admitido, não os documentos gerados pelo RH', () => {
    const d = detail([
      item({ label: 'RG', status: 'SUBMITTED' }),
      item({ label: 'Comprovante', status: 'RETURNED' }),
      item({ label: 'CPF', required: false }),
      item({ label: 'Contrato', kind: 'GENERATED_DOCUMENT' }),
    ]);
    expect(missingToSubmit(d).map((i) => i.label)).toEqual(['Comprovante']);
  });

  it('concluir exige todos os obrigatórios aprovados ou dispensados', () => {
    const d = detail([
      item({ label: 'RG', status: 'APPROVED' }),
      item({ label: 'ASO', status: 'WAIVED' }),
      item({ label: 'Contrato', kind: 'GENERATED_DOCUMENT', status: 'SUBMITTED' }),
      item({ label: 'Opcional', required: false }),
    ]);
    expect(blockingConclusion(d).map((i) => i.label)).toEqual(['Contrato']);
  });

  it('progresso da seção conta só o que é do admitido e sinaliza devolvido', () => {
    const p = sectionProgress({
      section: 'DOCUMENTS',
      items: [item({ status: 'SUBMITTED' }), item({ status: 'RETURNED' }), item({ kind: 'GENERATED_DOCUMENT' })],
    });
    expect(p).toEqual({ done: 1, total: 2, hasReturned: true });
  });

  it('documento em vigor é o último não substituído', () => {
    const doc = (id: string, superseded: boolean) => ({ id, superseded }) as AdmissionItem['documents'][number];
    expect(currentDocument(item({ documents: [doc('a', true), doc('b', false)] }))?.id).toBe('b');
    expect(currentDocument(item({}))).toBeNull();
  });

  it('CPF com dígitos verificadores, igual ao CpfValidator do backend', () => {
    expect(isValidCpf('529.982.247-25')).toBe(true);
    expect(isValidCpf('52998224724')).toBe(false);
    expect(isValidCpf('11111111111')).toBe(false);
  });

  it('quando começa, em palavras', () => {
    const today = new Date(2026, 11, 7); // segunda, 07/12/2026
    expect(whenLabel('2026-12-07', today)).toBe('hoje');
    expect(whenLabel('2026-12-08', today)).toBe('amanhã');
    expect(whenLabel('2026-12-11', today)).toBe('sexta-feira');
    expect(whenLabel('2026-12-30', today)).toBe('em 30/12/2026');
  });
});
