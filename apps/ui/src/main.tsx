import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { RouterProvider } from 'react-router';
import { MOCKS_ENABLED } from '@/api/mode';
import { initSession, onSessionEnded } from '@/api/session';
import { loginPath } from '@/features/auth/loginPath';
import { purgeLegacyDrafts } from '@/lib/drafts';
import { applyTheme } from '@/lib/theme';
import { PlatformProvider } from '@/platform/PlatformProvider';
import { webPlatform } from '@/platform/web';
import { router } from './router';
import './index.css';

const queryClient = new QueryClient({
  defaultOptions: { queries: { staleTime: 30_000, retry: 1 } },
});

async function start() {
  applyTheme();
  purgeLegacyDrafts();
  initSession(webPlatform);
  // Sessão encerrada por fora (refresh token vencido ou revogado): volta para o login, guardando a tela.
  onSessionEnded(() => {
    if (!window.location.pathname.startsWith('/entrar')) window.location.assign(loginPath(window.location.pathname));
  });
  if (MOCKS_ENABLED) {
    const { worker } = await import('@/api/mocks/browser');
    // Requisição sem handler vai para a rede de verdade, mas avisa no console.
    await worker.start({ onUnhandledRequest: 'warn', quiet: true });
    // Duas abas (ex.: RH e admitido) dividem o estado simulado: quando uma grava, a outra relê e refaz as consultas.
    const store = await import('@/api/mocks/admissionStore');
    window.addEventListener('storage', (e) => {
      if (e.key !== store.STORAGE_KEY) return;
      store.reloadFromStorage();
      void queryClient.invalidateQueries();
    });
  }

  createRoot(document.getElementById('root')!).render(
    <StrictMode>
      <PlatformProvider platform={webPlatform}>
        <QueryClientProvider client={queryClient}>
          <RouterProvider router={router} />
        </QueryClientProvider>
      </PlatformProvider>
    </StrictMode>,
  );
}

start();
