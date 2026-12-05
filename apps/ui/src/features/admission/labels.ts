// Textos de tela da admissão. Termo geral "colaborador" (DEC-RH-52); nunca "vínculo"/"membership" (DEC-RH-35).

import type { EmploymentType } from '@/api/types';
import type { AdmissionStatus, ItemStatus, JobLevel, RequirementSection } from './types';

export const statusLabel: Record<AdmissionStatus, string> = {
  AWAITING_ADMITTEE: 'Com o admitido',
  IN_REVIEW: 'Em revisão',
  RETURNED: 'Devolvida para ajustes',
  WITH_ACCOUNTANT: 'Com o contador',
  CONCLUDED: 'Concluída',
  CANCELLED: 'Cancelada',
};

/** O estado geral visto pelo admitido, sempre visível (§5.2). */
export const admitteeStatusLabel: Record<AdmissionStatus, string> = {
  AWAITING_ADMITTEE: 'Preencha as seções abaixo e envie para o RH quando terminar.',
  IN_REVIEW: 'O RH está revisando seus documentos.',
  RETURNED: 'O RH pediu alguns ajustes. Veja os itens destacados.',
  WITH_ACCOUNTANT: 'Seus documentos estão com a contabilidade.',
  CONCLUDED: 'Tudo pronto! Sua admissão foi concluída.',
  CANCELLED: 'Esta admissão foi encerrada.',
};

export const itemStatusLabel: Record<ItemStatus, string> = {
  PENDING: 'Pendente',
  SUBMITTED: 'Enviado',
  APPROVED: 'Aprovado',
  RETURNED: 'Devolvido',
  WAIVED: 'Dispensado',
};

export const sectionLabel: Record<RequirementSection, { title: string; why: string }> = {
  PERSONAL: { title: 'Sobre você', why: 'Seus dados para o contrato e o registro.' },
  DOCUMENTS: { title: 'Documentos', why: 'Comprovam o que você informou.' },
  CONTRACT: { title: 'Contrato', why: 'Os documentos que formalizam a sua entrada.' },
  HEALTH: { title: 'Saúde', why: 'O exame admissional obrigatório.' },
  BENEFITS: { title: 'Benefícios', why: 'O que você quer receber.' },
  DEPENDENTS: { title: 'Dependentes', why: 'Para salário-família e imposto de renda.' },
  BANK: { title: 'Dados bancários', why: 'Onde você vai receber.' },
  FIRST_DAY: { title: 'Primeiro dia', why: 'Para você chegar tranquilo.' },
};

export const employmentTypeLabel: Record<EmploymentType, string> = {
  CLT: 'CLT',
  CLT_TRIAL: 'CLT — experiência',
  CLT_FIXED_TERM: 'CLT — prazo determinado',
  APPRENTICE: 'Aprendiz',
  INTERN: 'Estágio',
  TEMPORARY: 'Temporário',
  CONTRACTOR: 'PJ',
};

export const jobLevelLabel: Record<JobLevel, string> = {
  JUNIOR: 'Júnior',
  MID: 'Pleno',
  SENIOR: 'Sênior',
  SPECIALIST: 'Especialista',
};

/** Tipos com prazo legal: a data de fim é obrigatória (mesma regra do backend, DEC-RH-66). */
export const requiresEndDate = (t: EmploymentType) => t !== 'CLT' && t !== 'CONTRACTOR';

export const timelineLabel: Record<string, string> = {
  CREATE: 'Admissão iniciada',
  INVITE: 'Convite gerado',
  ACCEPT_INVITE: 'Convite aceito',
  UPDATE_RECORD: 'Ficha atualizada',
  VIEW_SENSITIVE: 'Dados sensíveis consultados',
  UPLOAD_FILE: 'Arquivo enviado',
  ACKNOWLEDGE: 'Ciência registrada',
  SUBMIT: 'Enviada para revisão',
  APPROVE: 'Item aprovado',
  RETURN: 'Item devolvido',
  RETURN_BATCH: 'Devoluções enviadas',
  MARK_RETURN: 'Item marcado para devolver',
  WAIVE: 'Item dispensado',
  GENERATE_DOCUMENT: 'Documento gerado',
  EXPORT: 'Pacote enviado ao contador',
  REOPEN: 'Reaberta para revisão',
  CONCLUDE: 'Admissão concluída',
  CANCEL: 'Admissão cancelada',
};

export const dateBR = (iso: string | null | undefined) =>
  iso ? new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC' }).format(new Date(iso.length === 10 ? `${iso}T00:00:00Z` : iso)) : '—';

export const dateTimeBR = (iso: string) =>
  new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(iso));

export const money = (v: number | null | undefined) =>
  v == null ? '—' : new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(v);

/** "segunda-feira", "amanhã", "hoje", ou a data — para os cards do Início. */
export function whenLabel(iso: string, today = new Date()) {
  const day = new Date(`${iso}T00:00:00`);
  const base = new Date(today.getFullYear(), today.getMonth(), today.getDate());
  const diff = Math.round((day.getTime() - base.getTime()) / 86_400_000);
  if (diff === 0) return 'hoje';
  if (diff === 1) return 'amanhã';
  if (diff > 1 && diff < 7) return new Intl.DateTimeFormat('pt-BR', { weekday: 'long' }).format(day);
  return `em ${dateBR(iso)}`;
}
