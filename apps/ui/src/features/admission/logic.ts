// Regras de tela da admissão, puras (testadas em logic.test.ts). Espelham a máquina de estados do backend
// (AdmissionStateMachine.java) só no que a tela precisa para mostrar ou esconder ações; quem decide é o servidor.

import type { AdmissionDetail, AdmissionItem, AdmissionSection, AdmissionStatus, ItemStatus, RequirementSection } from './types';

export const admitteeCanEdit = (s: AdmissionStatus) => s === 'AWAITING_ADMITTEE' || s === 'RETURNED';
/** O RH confere cada item quando ele chega, não só depois do envio final (DEC-RH-91). */
export const canReview = (s: AdmissionStatus) => s === 'AWAITING_ADMITTEE' || s === 'IN_REVIEW' || s === 'RETURNED';
export const canGenerate = (s: AdmissionStatus) => s === 'AWAITING_ADMITTEE' || s === 'IN_REVIEW' || s === 'RETURNED';
export const canExport = (s: AdmissionStatus) => s === 'IN_REVIEW' || s === 'WITH_ACCOUNTANT';
export const canConclude = (s: AdmissionStatus) => s === 'IN_REVIEW' || s === 'WITH_ACCOUNTANT';
export const isTerminal = (s: AdmissionStatus) => s === 'CONCLUDED' || s === 'CANCELLED';

export const isResolved = (s: ItemStatus) => s === 'APPROVED' || s === 'WAIVED';

/** O admitido age no item? (documento gerado é com o RH). */
export const filledByAdmittee = (item: AdmissionItem) => item.kind !== 'GENERATED_DOCUMENT';

/** Item que o admitido ainda pode mexer: pendente, enviado (antes da revisão) ou devolvido. */
export const admitteeCanTouch = (item: AdmissionItem) =>
  item.status === 'PENDING' || item.status === 'SUBMITTED' || item.status === 'RETURNED';

/**
 * Grupo de tela de cada seção do catálogo (DEC-RH-74). A seção continua no banco e ordena os itens; a tela agrupa por
 * assunto: vaga, ficha, documentos enviados pelo admitido e documentos gerados pelo RH.
 */
export type ItemGroup = 'JOB' | 'RECORD' | 'SENT' | 'GENERATED';

export const sectionGroup: Record<RequirementSection, ItemGroup> = {
  PERSONAL: 'RECORD',
  BENEFITS: 'RECORD',
  DEPENDENTS: 'RECORD',
  BANK: 'RECORD',
  DOCUMENTS: 'SENT',
  HEALTH: 'SENT',
  CONTRACT: 'GENERATED',
  FIRST_DAY: 'JOB',
};

/** Itens dos grupos pedidos, na ordem das seções (a ordem que o servidor manda). */
export function itemsIn(detail: AdmissionDetail, ...groups: ItemGroup[]): AdmissionItem[] {
  return detail.sections.filter((s) => groups.includes(sectionGroup[s.section])).flatMap((s) => s.items);
}

/** Progresso de uma lista de itens do ponto de vista do admitido. */
export function itemsProgress(items: AdmissionItem[]) {
  return sectionProgress({ section: 'PERSONAL', items });
}

/** Progresso de uma seção do ponto de vista do admitido: quantos dos itens dele já foram enviados ou resolvidos. */
export function sectionProgress(section: AdmissionSection) {
  const mine = section.items.filter(filledByAdmittee);
  const done = mine.filter((i) => i.status !== 'PENDING' && i.status !== 'RETURNED').length;
  return { done, total: mine.length, hasReturned: mine.some((i) => i.status === 'RETURNED') };
}

/** Obrigatórios do admitido que ainda faltam para poder enviar (mesma regra do AdmissionService.submit). */
export function missingToSubmit(detail: AdmissionDetail): AdmissionItem[] {
  return detail.sections
    .flatMap((s) => s.items)
    .filter((i) => i.required && filledByAdmittee(i) && (i.status === 'PENDING' || i.status === 'RETURNED'));
}

/** Obrigatórios ainda não aprovados nem dispensados (bloqueiam concluir e exportar). */
export function blockingConclusion(detail: AdmissionDetail): AdmissionItem[] {
  return detail.sections.flatMap((s) => s.items).filter((i) => i.required && !isResolved(i.status));
}

/** Documento em vigor de um item: o último que ninguém substituiu. */
export const currentDocument = (item: AdmissionItem) => [...item.documents].reverse().find((d) => !d.superseded) ?? null;

export type Tone = 'neutral' | 'brand' | 'warning' | 'ok';

export const itemTone: Record<ItemStatus, Tone> = {
  PENDING: 'neutral',
  SUBMITTED: 'brand',
  APPROVED: 'ok',
  RETURNED: 'warning',
  WAIVED: 'neutral',
};

export const statusTone: Record<AdmissionStatus, Tone> = {
  AWAITING_ADMITTEE: 'neutral',
  IN_REVIEW: 'brand',
  RETURNED: 'warning',
  WITH_ACCOUNTANT: 'brand',
  CONCLUDED: 'ok',
  CANCELLED: 'neutral',
};

/** CPF com os dígitos verificadores (mesma conta do CpfValidator.java), para avisar antes de enviar. */
export function isValidCpf(raw: string) {
  const d = raw.replace(/\D/g, '');
  if (d.length !== 11 || /^(\d)\1{10}$/.test(d)) return false;
  const digit = (len: number) => {
    let sum = 0;
    for (let i = 0; i < len; i++) sum += Number(d[i]) * (len + 1 - i);
    const rest = (sum * 10) % 11;
    return rest === 10 ? 0 : rest;
  };
  return digit(9) === Number(d[9]) && digit(10) === Number(d[10]);
}
