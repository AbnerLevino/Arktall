import { useSyncExternalStore } from 'react';

// Tema das telas (Configurações → Aparência). É preferência deste computador, guardada no localStorage (vale igual na
// web e no webview do Tauri; não é segredo, então não passa pelo secureStore da Platform). O tema é só o atributo
// data-theme do <html>: as cores moram em index.css.

/** Cores da miniatura de cada tema na Aparência (cópia fixa das de index.css: a miniatura mostra o tema que NÃO está
 *  aplicado, então não dá para usar as variáveis). */
export interface ThemePreview {
  bg: string;
  surface: string;
  border: string;
  text: string;
  muted: string;
  brand: string;
  active: string;
}

const LIGHT = { bg: '#f6f3ed', surface: '#ffffff', border: '#e4ddd1', text: '#1e1b17', muted: '#cfc7ba' };

export const THEMES = [
  {
    id: 'escuro',
    label: 'Escuro',
    description: 'Azul-marinho, a paleta original.',
    preview: { bg: '#0d1020', surface: '#151a2d', border: '#242c45', text: '#f1f3fa', muted: '#3a4566', brand: '#657bff', active: '#1e2a78' },
  },
  { id: 'petroleo', label: 'Petróleo', description: 'Claro, com verde-petróleo.', preview: { ...LIGHT, brand: '#1f5f55', active: '#e1ede9' } },
  { id: 'terracota', label: 'Terracota', description: 'Claro, com terracota.', preview: { ...LIGHT, brand: '#a84a28', active: '#f5e4dc' } },
  { id: 'grafite', label: 'Grafite', description: 'Claro, grafite com bronze.', preview: { ...LIGHT, brand: '#1f1d1a', active: '#e8e2d8' } },
] as const satisfies readonly { id: string; label: string; description: string; preview: ThemePreview }[];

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
