/** Caminho do login guardando onde a pessoa estava (`?next=`), para voltar depois de entrar. */
export function loginPath(from: string) {
  return from === '/' || from.startsWith('/entrar') ? '/entrar' : `/entrar?next=${encodeURIComponent(from)}`;
}
