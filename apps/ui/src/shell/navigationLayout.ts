import { useSyncExternalStore } from 'react';

// Laboratório de layouts de navegação (fase experimental): cinco arquiteturas da mesma casca, trocadas na hora
// em Configurações → Aparência (LayoutOptions). Cada layout é só uma combinação declarativa de duas peças — onde fica a
// navegação global (apps do Arktall) e onde fica a navegação do app aberto. O Shell (layouts.tsx) lê a combinação e
// monta as peças; nenhuma tela sabe qual layout está ativo.
//
// Preferência visual deste computador, guardada no localStorage como o tema. Não tem nada a ver com plano, permissão
// ou módulo contratado.

/** Navegação global: barra de apps vertical (AppRail) ou cabeçalho horizontal (GlobalHeader). */
export type GlobalNav = 'rail' | 'header';

/**
 * Navegação do app aberto:
 * - `sidebar`     menu lateral fixo (AppSidebar)
 * - `collapsible` menu lateral que recolhe para só os ícones
 * - `tabs`        abas horizontais no topo do conteúdo (AppTabs)
 * - `trail`       trilha contextual "RH / Admissões / Carla Mendes" com seletores (ContextTrail)
 */
export type AppNav = 'sidebar' | 'collapsible' | 'tabs' | 'trail';

export const NAV_LAYOUTS = [
  {
    id: 'abas',
    number: '01',
    label: 'Barra de apps + abas',
    description: 'O menu do app vira abas horizontais no topo do conteúdo.',
    global: 'rail',
    app: 'tabs',
  },
  {
    id: 'recolhivel',
    number: '02',
    label: 'Duas barras, menu recolhível',
    description: 'O menu do app recolhe para os ícones e o conteúdo ganha a largura.',
    global: 'rail',
    app: 'collapsible',
  },
  {
    id: 'cabecalho',
    number: '03',
    label: 'Cabeçalho global + menu do app',
    description: 'A plataforma sobe para um cabeçalho; a lateral do app mostra só os ícones, com o nome ao passar o mouse.',
    global: 'header',
    app: 'sidebar',
  },
  {
    id: 'trilha',
    number: '04',
    label: 'Barra de apps + trilha',
    description: 'Sem menu lateral do app: trilha com seletores no topo da tela.',
    global: 'rail',
    app: 'trail',
  },
  {
    id: 'original',
    number: '05',
    label: 'Estrutura atual',
    description: 'Barra de apps e menu do app, lado a lado. A referência.',
    global: 'rail',
    app: 'sidebar',
  },
] as const satisfies readonly {
  id: string;
  number: string;
  label: string;
  description: string;
  global: GlobalNav;
  app: AppNav;
}[];

export type NavLayout = (typeof NAV_LAYOUTS)[number];
export type NavLayoutId = NavLayout['id'];

const DEFAULT: NavLayoutId = 'original';

/** Valor guardado no localStorage, observável pelo React e sincronizado entre abas. */
function storedValue<T>(key: string, parse: (raw: string | null) => T, fallback: T) {
  const listeners = new Set<() => void>();
  const read = () => {
    try {
      return parse(localStorage.getItem(key));
    } catch {
      return fallback;
    }
  };
  if (typeof window !== 'undefined') {
    window.addEventListener('storage', (e) => {
      if (e.key === key) listeners.forEach((l) => l());
    });
  }
  return {
    set(value: T) {
      try {
        localStorage.setItem(key, String(value));
      } catch {
        // armazenamento bloqueado: vale até recarregar
      }
      listeners.forEach((l) => l());
    },
    use(): T {
      return useSyncExternalStore(
        (l) => {
          listeners.add(l);
          return () => listeners.delete(l);
        },
        read,
        () => fallback,
      );
    },
  };
}

const layoutStore = storedValue<NavLayoutId>(
  'arktall.lab.navLayout',
  (raw) => NAV_LAYOUTS.find((l) => l.id === raw)?.id ?? DEFAULT,
  DEFAULT,
);

export const setNavLayout = layoutStore.set;

export function useNavLayout(): NavLayout {
  const id = layoutStore.use();
  return NAV_LAYOUTS.find((l) => l.id === id)!;
}

/** Menu do app recolhido (layout 02). */
const collapsedStore = storedValue('arktall.lab.sidebarCollapsed', (raw) => raw === 'true', false);

export const setSidebarCollapsed = collapsedStore.set;
export const useSidebarCollapsed = collapsedStore.use;

/** Menu do app aberto com os nomes (layout 03). Começa só com os ícones; quem prefere os nomes expande, e fica salvo. */
const headerExpandedStore = storedValue('arktall.lab.headerSidebarExpanded', (raw) => raw === 'true', false);

export const setHeaderSidebarExpanded = headerExpandedStore.set;
export const useHeaderSidebarExpanded = headerExpandedStore.use;

/** Tela estreita (abaixo do breakpoint md do Tailwind): os layouts novos recolhem a navegação sozinhos. */
const narrowQuery = '(max-width: 767px)';

export function useNarrowScreen(): boolean {
  return useSyncExternalStore(
    (l) => {
      const mq = window.matchMedia(narrowQuery);
      mq.addEventListener('change', l);
      return () => mq.removeEventListener('change', l);
    },
    () => window.matchMedia(narrowQuery).matches,
    () => false,
  );
}
