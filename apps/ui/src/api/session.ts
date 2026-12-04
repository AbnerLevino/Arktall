// Sessão do modo real (DEC-RH-82). O access token (15 min) fica só em memória; o refresh token (30 dias) fica no
// secureStore da Platform — no desktop, o cofre do sistema; na web, o armazenamento do navegador (DEC-RH-39).
// A renovação acontece sozinha um pouco antes de o access token vencer, e uma renovação em andamento é compartilhada.

import { clearAllDrafts } from '@/lib/drafts';
import type { Platform } from '@/platform/platform';
import { API_URL } from './mode';

const REFRESH_KEY = 'arktall.refreshToken';
const RENEW_MARGIN_MS = 30_000;

let platform: Platform | null = null;
let accessToken: string | null = null;
let renewing: Promise<string | null> | null = null;
const endedListeners = new Set<() => void>();

export function initSession(p: Platform) {
  platform = p;
}

/** Avisado quando a sessão acaba sem a pessoa pedir (refresh token vencido ou revogado). */
export function onSessionEnded(listener: () => void) {
  endedListeners.add(listener);
  return () => endedListeners.delete(listener);
}

function expiresAt(token: string): number {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    return (JSON.parse(atob(payload)) as { exp: number }).exp * 1000;
  } catch {
    return 0;
  }
}

/** Token válido para a próxima chamada, renovando se preciso; null = sem sessão. */
export async function getAccessToken(): Promise<string | null> {
  if (accessToken && expiresAt(accessToken) - Date.now() > RENEW_MARGIN_MS) return accessToken;
  return renew();
}

export function renew(): Promise<string | null> {
  renewing ??= (async () => {
    const refreshToken = await platform?.secureStore.get(REFRESH_KEY);
    if (!refreshToken) return null;
    const res = await fetch(`${API_URL}/api/sessions/renew`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify({ refreshToken }),
    }).catch(() => null);
    if (!res) return null; // sem rede: mantém o refresh token para tentar de novo
    if (!res.ok) {
      await clear();
      endedListeners.forEach((l) => l());
      return null;
    }
    accessToken = ((await res.json()) as { accessToken: string }).accessToken;
    return accessToken;
  })().finally(() => {
    renewing = null;
  });
  return renewing;
}

export async function startSession(session: { accessToken: string; refreshToken: string }) {
  accessToken = session.accessToken;
  await platform?.secureStore.set(REFRESH_KEY, session.refreshToken);
}

/** Sair: revoga no backend (melhor esforço) e apaga localmente. */
export async function endSession() {
  const refreshToken = await platform?.secureStore.get(REFRESH_KEY);
  if (refreshToken) {
    await fetch(`${API_URL}/api/sessions`, {
      method: 'DELETE',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken }),
    }).catch(() => null);
  }
  await clear();
}

async function clear() {
  accessToken = null;
  clearAllDrafts();
  await platform?.secureStore.remove(REFRESH_KEY);
}
