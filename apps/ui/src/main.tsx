import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { RouterProvider } from 'react-router';
import { MOCKS_ENABLED } from '@/api/mode';
import { PlatformProvider } from '@/platform/PlatformProvider';
import { webPlatform } from '@/platform/web';
import { router } from './router';
import './index.css';

const queryClient = new QueryClient({
  defaultOptions: { queries: { staleTime: 30_000, retry: 1 } },
});

async function start() {
  if (MOCKS_ENABLED) {
    const { worker } = await import('@/api/mocks/browser');
    // Requisição sem handler vai para a rede de verdade, mas avisa no console.
    await worker.start({ onUnhandledRequest: 'warn', quiet: true });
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
