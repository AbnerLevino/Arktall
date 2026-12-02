import { useSyncExternalStore } from 'react';

// Tema das telas (Configurações → Aparência). É preferência deste computador, guardada no localStorage (vale igual na
// web e no webview do Tauri; não é segredo, então não passa pelo secureStore da Platform). O tema é só o atributo
// data-theme do <html>: as cores moram em index.css.

export const THEMES = [
  { id: 'escuro', label: 'Escuro', description: 'Azul-marinho, a paleta original.', swatch: ['#0d1020', '#151a2d', '#657bff'] },
  { id: 'petroleo', label: 'Petróleo', description: 'Claro, com verde-petróleo.', swatch: ['#f6f3ed', '#ffffff', '#1f5f55'] },
  { id: 'terracota', label: 'Terracota', description: 'Claro, com terracota.', swatch: ['#f6f3ed', '#ffffff', '#a84a28'] },
  { id: 'grafite', label: 'Grafite', description: 'Claro, grafite com bronze.', swatch: ['#f6f3ed', '#ffffff', '#1f1d1a'] },
] as const;

export type ThemeId = (typeof THEMES)[number]['id'];

const KEY = 'arktall.theme';
const DEFAULT: ThemeId = 'escuro';
const listeners = new Set<() => void>();

function isTheme(v: unknown): v is ThemeId {
  return THEMES.some((t) => t.id === v);
}

export function currentTheme(): ThemeId {
  try {
    const saved = localStorage.getItem(KEY);
    return isTheme(saved) ? saved : DEFAULT;
  } catch {
    return DEFAULT;
  }
}

/** Aplica o tema guardado no <html>. Chamado antes do primeiro render, para a tela não piscar no tema errado. */
export function applyTheme(theme: ThemeId = currentTheme()) {
  document.documentElement.dataset.theme = theme;
}

export function setTheme(theme: ThemeId) {
  try {
    localStorage.setItem(KEY, theme);
  } catch {
    // armazenamento bloqueado: vale até recarregar
  }
  applyTheme(theme);
  listeners.forEach((l) => l());
}

// Outra aba trocou o tema: acompanha.
if (typeof window !== 'undefined') {
  window.addEventListener('storage', (e) => {
    if (e.key !== KEY) return;
    applyTheme();
    listeners.forEach((l) => l());
  });
}

export function useTheme(): ThemeId {
  return useSyncExternalStore(
    (l) => {
      listeners.add(l);
      return () => listeners.delete(l);
    },
    currentTheme,
    () => DEFAULT,
  );
}
