// Textos do caminho da admissão (DEC-RH-99). A API manda códigos; os textos moram aqui.

import { dateBR } from '../labels';
import type { NextAction, Party, StepCode } from './types';

export const stepLabel: Record<StepCode, string> = {
  PROPOSAL: 'Proposta',
  COLLECTION: 'Coleta',
  MEDICAL_EXAM: 'Exame',
  SIGNATURES: 'Assinaturas',
  REGISTRATION: 'Registro',
  FIRST_DAY: 'Primeiro dia',
};

/** "Com quem" (DEC-RH-97), do ponto de vista do RH. */
export const partyLabel: Record<Party, string> = {
  HR: 'RH',
  ADMITTEE: 'a pessoa',
  ACCOUNTANT: 'o registro',
  MANAGER: 'o gestor',
};

const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`;

/** Frase do próximo passo, com o primeiro nome da pessoa. */
export function nextActionText(next: NextAction, firstName: string): string {
  switch (next.kind) {
    case 'WAIT_ACCEPTANCE':
      return `Esperando ${firstName} aceitar o convite`;
    case 'REVIEW':
      return `Conferir ${plural(next.count, 'item enviado', 'itens enviados')}`;
    case 'GENERATE':
      return next.count > 0 ? `Gerar ${plural(next.count, 'documento', 'documentos')}` : 'Revisar os documentos gerados';
    case 'WAIT_ADMITTEE':
      return next.count > 0
        ? `Esperando ${firstName}: ${plural(next.count, 'item falta', 'itens faltam')}`
        : `Esperando ${firstName} enviar para o RH`;
    case 'SEND_TO_REGISTRATION':
      return 'Enviar ao responsável pelo registro';
    case 'WAIT_REGISTRATION':
      return 'Esperando o recibo do registro';
    case 'CONCLUDE':
      return 'Concluir a admissão';
    case 'PREPARE_FIRST_DAY':
      return 'Preparar o primeiro dia';
  }
}

/** O próximo passo é do RH (botão) ou de outra pessoa (aviso)? */
export const isHrAction = (next: NextAction) => next.party === 'HR';

export const dueText = (code: StepCode, due: string | null) => {
  if (!due) return null;
  return code === 'FIRST_DAY' ? `início ${dateBR(due)}` : `até ${dateBR(due)}`;
};
