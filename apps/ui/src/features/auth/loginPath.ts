/** Caminho do login guardando onde a pessoa estava (`?next=`), para voltar depois de entrar. */
export function loginPath(from: string) {
  return from === '/' || from.startsWith('/entrar') ? '/entrar' : `/entrar?next=${encodeURIComponent(from)}`;
}

/** Só caminhos internos: `?next=https://outro-site` viraria um redirecionamento aberto. */
export function safeNext(raw: string | null): string {
  return raw && raw.startsWith('/') && !raw.startsWith('//') ? raw : '/';
}

// O Google/Microsoft não devolve o ?next=: ele atravessa a ida e a volta guardado nesta aba.
const NEXT_KEY = 'arktall.loginNext';

export function rememberNext(next: string) {
  try {
    sessionStorage.setItem(NEXT_KEY, next);
  } catch {
    // sem armazenamento: volta para o início
  }
}

export function takeRememberedNext(): string {
  try {
    const v = sessionStorage.getItem(NEXT_KEY);
    sessionStorage.removeItem(NEXT_KEY);
    return safeNext(v);
  } catch {
    return '/';
  }
}
