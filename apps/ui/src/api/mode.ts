/**
 * De onde as telas tiram os dados (DEC-RH-82): `mock` (MSW, dados simulados no navegador) ou `real` (backend Java).
 *
 * - `VITE_USE_MOCKS=true|false` força o modo e esconde a chave (usado nos E2E e em builds especiais).
 * - Em desenvolvimento, sem a variável, vale a escolha de Configurações → Aparência (localStorage), começando no mock.
 * - Build de produção: sempre `real`, sem a chave.
 * Trocar recarrega a página: o MSW só liga ou desliga no carregamento.
 */
export type DataSource = 'mock' | 'real';

const KEY = 'arktall.dataSource';
const forced = import.meta.env.VITE_USE_MOCKS;

function stored(): DataSource | null {
  try {
    const v = localStorage.getItem(KEY);
    return v === 'mock' || v === 'real' ? v : null;
  } catch {
    return null;
  }
}

export const DATA_SOURCE: DataSource =
  forced === 'true' ? 'mock' : forced === 'false' ? 'real' : import.meta.env.DEV ? (stored() ?? 'mock') : 'real';

export const MOCKS_ENABLED = DATA_SOURCE === 'mock';

/** A chave aparece só em desenvolvimento e quando nenhuma variável fixou o modo. */
export const DATA_SOURCE_SWITCHABLE = import.meta.env.DEV && forced !== 'true' && forced !== 'false';

/** Endereço do backend. No mock as chamadas são relativas (o MSW intercepta); no real, o Spring na 8080. */
export const API_URL: string = import.meta.env.VITE_API_URL ?? (MOCKS_ENABLED ? '' : 'http://localhost:8080');

export function setDataSource(source: DataSource) {
  try {
    localStorage.setItem(KEY, source);
  } catch {
    return;
  }
  window.location.assign('/');
}
