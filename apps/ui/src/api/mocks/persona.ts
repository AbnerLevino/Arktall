// Quem está "logado" no modo simulado. Sem login de verdade até a casca ligar no backend.
// Além das personas fixas (data.ts), o convite cria personas "convidadas" com o e-mail exato do convite, guardadas
// no localStorage — no backend real, isso é a pessoa criando a conta com esse e-mail.

import { personas } from './data';

const KEY = 'arktall.mock.personId';
const EXTRA_KEY = 'arktall.mock.extraPersonas';

export interface Persona {
  personId: string;
  name: string;
  email: string;
  hint: string;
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
    return localStorage.getItem(KEY) ?? personas[0].personId;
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
