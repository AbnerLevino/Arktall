// Rascunhos de formulário (ex.: ficha da admissão). Ficam no sessionStorage: valem só enquanto a aba está aberta e
// somem ao fechá-la, então não sobram dados pessoais (CPF, conta) num computador compartilhado. Sair da conta apaga
// todos. Seções com dado sensível (LGPD art. 11) não usam rascunho.

const PREFIX = 'arktall.draft.';

function store(): Storage | null {
  try {
    return typeof sessionStorage === 'undefined' ? null : sessionStorage;
  } catch {
    return null;
  }
}

export function readDraft<T>(key: string): T | null {
  try {
    const raw = store()?.getItem(PREFIX + key);
    return raw ? (JSON.parse(raw) as T) : null;
  } catch {
    return null;
  }
}

/** Grava o rascunho; false se não há armazenamento (o rascunho vale só nesta tela). */
export function writeDraft(key: string, value: unknown): boolean {
  try {
    const s = store();
    if (!s) return false;
    s.setItem(PREFIX + key, JSON.stringify(value));
    return true;
  } catch {
    return false;
  }
}

export function removeDraft(key: string) {
  try {
    store()?.removeItem(PREFIX + key);
  } catch {
    // sem armazenamento: nada a apagar
  }
}

function removeWithPrefix(s: Storage | null) {
  if (!s) return;
  for (let i = s.length - 1; i >= 0; i--) {
    const k = s.key(i);
    if (k?.startsWith(PREFIX)) s.removeItem(k);
  }
}

/** Apaga todos os rascunhos (ao sair da conta) e os que versões antigas deixaram no localStorage. */
export function clearAllDrafts() {
  try {
    removeWithPrefix(store());
    removeWithPrefix(typeof localStorage === 'undefined' ? null : localStorage);
  } catch {
    // idem
  }
}

/** Versões anteriores gravavam o rascunho no localStorage, onde ele não expirava: apaga o que tiver sobrado. */
export function purgeLegacyDrafts() {
  try {
    removeWithPrefix(typeof localStorage === 'undefined' ? null : localStorage);
  } catch {
    // idem
  }
}
