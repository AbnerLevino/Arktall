// Quem está "logado" no modo simulado. Sem login de verdade até a casca ligar no backend.

import { personas } from './data';

const KEY = 'arktall.mock.personId';

export function currentPersonaId(): string {
  try {
    return localStorage.getItem(KEY) ?? personas[0].personId;
  } catch {
    return personas[0].personId;
  }
}

export function switchPersona(personId: string) {
  try {
    localStorage.setItem(KEY, personId);
  } catch {
    // sem armazenamento, a troca vale só até recarregar
  }
}
