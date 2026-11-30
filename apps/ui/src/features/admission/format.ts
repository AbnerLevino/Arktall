// Máscaras e validações dos campos da ficha (mesmas regras do backend: RecordForms.java e CpfValidator.java).
// A tela mostra formatado; o que vai para a API segue o formato que o backend aceita.

import { isValidCpf } from './logic';

export const digits = (s: string) => s.replace(/\D/g, '');

/** Aplica uma máscara onde "9" é um dígito: mask('52998224725', '999.999.999-99'). */
export function mask(value: string, pattern: string) {
  const d = digits(value);
  let out = '';
  let i = 0;
  for (const ch of pattern) {
    if (i >= d.length) break;
    if (ch === '9') out += d[i++];
    else out += ch;
  }
  return out;
}

export const formatCpf = (v: string) => mask(v, '999.999.999-99');
export const formatCep = (v: string) => mask(v, '99999-999');
export const formatPis = (v: string) => mask(v, '999.99999.99-9');
/** Celular com 9 dígitos ou fixo com 8: (11) 99999-0000 / (11) 3333-0000. */
export const formatPhone = (v: string) => (digits(v).length > 10 ? mask(v, '(99) 99999-9999') : mask(v, '(99) 9999-9999'));

export const UFS = ['AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA', 'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO'];

export const BANKS: { code: string; name: string }[] = [
  { code: '001', name: 'Banco do Brasil' },
  { code: '033', name: 'Santander' },
  { code: '077', name: 'Inter' },
  { code: '104', name: 'Caixa' },
  { code: '237', name: 'Bradesco' },
  { code: '260', name: 'Nubank' },
  { code: '290', name: 'PagBank' },
  { code: '336', name: 'C6 Bank' },
  { code: '341', name: 'Itaú' },
  { code: '380', name: 'PicPay' },
  { code: '748', name: 'Sicredi' },
  { code: '756', name: 'Sicoob' },
];

const REQUIRED = 'Obrigatório';

/** Mensagens por campo; vazio = válido. `str(v)` já vem sem espaços nas pontas. */
export const rules = {
  required: (v: string) => (v.trim() ? null : REQUIRED),
  cpf: (v: string, required = true) =>
    !digits(v) ? (required ? REQUIRED : null) : digits(v).length < 11 ? 'CPF incompleto' : isValidCpf(v) ? null : 'CPF inválido: confira os números',
  cep: (v: string) => (!digits(v) ? REQUIRED : digits(v).length !== 8 ? 'CEP com 8 dígitos' : null),
  phone: (v: string, required = true) =>
    !digits(v) ? (required ? REQUIRED : null) : digits(v).length < 10 ? 'Telefone com DDD' : null,
  pastDate: (v: string, required = true) => {
    if (!v) return required ? REQUIRED : null;
    const d = new Date(`${v}T00:00:00`);
    if (Number.isNaN(d.getTime())) return 'Data inválida';
    return d.getTime() >= Date.now() ? 'A data precisa ser no passado' : null;
  },
  pis: (v: string) => (!digits(v) ? null : digits(v).length !== 11 ? 'PIS/NIS com 11 dígitos' : null),
  email: (v: string) => (!v.trim() ? null : /^\S+@\S+\.\S+$/.test(v.trim()) ? null : 'E-mail inválido'),
  bankCode: (v: string) => (!digits(v) ? REQUIRED : digits(v).length !== 3 ? 'Código com 3 dígitos' : null),
};
