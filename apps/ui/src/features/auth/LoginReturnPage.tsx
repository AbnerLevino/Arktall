import { useQueryClient } from '@tanstack/react-query';
import { Loader2 } from 'lucide-react';
import { useEffect, useRef } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { API_URL } from '@/api/mode';
import { startSession } from '@/api/session';
import { takeRememberedNext } from './loginPath';

/**
 * Volta do Google/Microsoft (DEC-RH-81): troca o código de uso único pela sessão do Arktall e segue para onde a pessoa
 * ia. O código some da barra de endereço na hora (replace), e uma segunda troca falharia de qualquer forma.
 */
export function LoginReturnPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const qc = useQueryClient();
  const started = useRef(false); // StrictMode roda o efeito duas vezes em dev; o código só pode ser trocado uma

  useEffect(() => {
    if (started.current) return;
    started.current = true;
    const code = params.get('code');
    (async () => {
      const res = code
        ? await fetch(`${API_URL}/api/sessions/handoff`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
            body: JSON.stringify({ code }),
          }).catch(() => null)
        : null;
      if (!res?.ok) {
        navigate('/entrar?erro=falhou', { replace: true });
        return;
      }
      await startSession((await res.json()) as { accessToken: string; refreshToken: string });
      qc.clear();
      navigate(takeRememberedNext(), { replace: true });
    })();
  }, [params, navigate, qc]);

  return (
    <div className="flex h-full items-center justify-center p-6 text-sm text-muted">
      <Loader2 className="mr-2 size-4 animate-spin" /> Entrando no Arktall…
    </div>
  );
}
