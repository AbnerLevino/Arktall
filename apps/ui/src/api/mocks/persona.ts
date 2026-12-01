// Quem está "logado" no modo simulado. Sem login de verdade até a casca ligar no backend.
// Além das personas fixas (data.ts), o convite cria personas "convidadas" com o e-mail exato do convite, guardadas
// no localStorage — no backend real, isso é a pessoa criando a conta com esse e-mail.
// A pessoa logada vale **por aba** (sessionStorage), para ver dois lados ao mesmo tempo (ex.: RH numa aba, admitido na
// outra). Abrir com `?persona=p-marina` escolhe a pessoa daquela aba. O localStorage guarda só a última escolhida, para
// abas novas começarem nela.

import { personas } from './data';

const KEY = 'arktall.mock.personId';
const EXTRA_KEY = 'arktall.mock.extraPersonas';

export interface Persona {
  personId: string;
  name: string;
  email: string;
  hint: string;
}

// `?persona=<personId>` na URL fixa a pessoa desta aba (lido uma vez, ao carregar o módulo).
try {
  const fromUrl = new URLSearchParams(window.location.search).get('persona');
  if (fromUrl) sessionStorage.setItem(KEY, fromUrl);
} catch {
  // fora do navegador (testes de unidade)
}

function extraPersonas(): Persona[] {
  try {
    return JSON.parse(localStorage.getItem(EXTRA_KEY) ?? '[]') as Persona[];
  } catch {
    return [];
  }
}

export function allPersonas(): Persona[] {
  return [...personas, ...extraPersonas()];
}

export function currentPersonaId(): string {
  try {
    return sessionStorage.getItem(KEY) ?? localStorage.getItem(KEY) ?? personas[0].personId;
  } catch {
    return personas[0].personId;
  }
}

export function currentPersona(): Persona {
  const id = currentPersonaId();
  return allPersonas().find((p) => p.personId === id) ?? personas[0];
}

export function switchPersona(personId: string) {
  try {
    sessionStorage.setItem(KEY, personId);
    localStorage.setItem(KEY, personId);
  } catch {
    // sem armazenamento, a troca vale só até recarregar
  }
}

/** Persona com este e-mail (a existente, ou uma nova "convidada"). */
export function personaForEmail(name: string, email: string): Persona {
  const found = allPersonas().find((p) => p.email.toLowerCase() === email.toLowerCase());
  if (found) return found;
  const persona: Persona = {
    personId: `p-inv-${email.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`,
    name,
    email,
    hint: 'convidada pelo link',
  };
  try {
    localStorage.setItem(EXTRA_KEY, JSON.stringify([...extraPersonas(), persona]));
  } catch {
    // idem
  }
  return persona;
}
