import type { ComponentType } from 'react';
import { useMatches } from 'react-router';

/** O que uma rota declara para a casca (no `handle` da rota, em router.tsx). */
export interface RouteHandle {
  /** Tela larga: o conteúdo usa a largura toda (ex.: detalhe da admissão — DEC-RH-74). */
  wide?: boolean;
  /**
   * Último elo da trilha contextual (layout 04), abaixo da página do app: texto fixo ou componente que busca o nome
   * (ex.: o nome da pessoa no detalhe da admissão).
   */
  crumb?: string | ComponentType;
}

/** Junta os handles das rotas casadas; a rota mais funda vence. */
export function useRouteHandle(): RouteHandle {
  return Object.assign({}, ...useMatches().map((m) => (m.handle as RouteHandle | undefined) ?? {}));
}
