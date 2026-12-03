import { zodResolver } from '@hookform/resolvers/zod';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Loader2 } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { useForm } from 'react-hook-form';
import { Navigate, useNavigate, useSearchParams } from 'react-router';
import { z } from 'zod';
import { API_URL, MOCKS_ENABLED } from '@/api/mode';
import { startSession } from '@/api/session';
import { ArktallMark } from '@/components/ArktallMark';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Field, Input } from '@/components/ui/field';
import { cn } from '@/lib/cn';
import { rememberNext, safeNext } from './loginPath';

// Regras iguais às do backend (OpenSessionRequest / RegisterPersonRequest), para o erro aparecer antes de enviar.
const loginSchema = z.object({
  email: z.email('Informe um e-mail válido.'),
  password: z.string().min(1, 'Informe a senha.'),
});
const signUpSchema = z.object({
  name: z.string().trim().min(1, 'Informe seu nome.').max(150, 'Até 150 caracteres.'),
  email: z.email('Informe um e-mail válido.'),
  password: z.string().min(8, 'A senha precisa de pelo menos 8 caracteres.').max(72, 'Até 72 caracteres.'),
});
type LoginForm = z.infer<typeof loginSchema>;
type SignUpForm = z.infer<typeof signUpSchema>;

async function post<T>(path: string, body: unknown): Promise<T> {
  const res = await fetch(`${API_URL}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: JSON.stringify(body),
  });
  if (!res.ok) {
    const err = (await res.json().catch(() => null)) as { message?: string } | null;
    throw new Error(err?.message ?? `Erro ${res.status}`);
  }
  return (await res.json()) as T;
}

/**
 * Entrada no modo real (DEC-RH-82): entrar com e-mail e senha ou criar a conta (quem chega por convite ainda não
 * tem conta). Depois volta para `?next=` (ex.: o link do convite) ou para o início. No modo simulado não há login:
 * a pessoa escolhe a persona no menu da conta.
 */
export function LoginPage() {
  const [params] = useSearchParams();
  const next = safeNext(params.get('next'));
  const [mode, setMode] = useState<'login' | 'signup'>('login');
  const navigate = useNavigate();
  const qc = useQueryClient();
  const error = params.get('erro');

  if (MOCKS_ENABLED) return <Navigate to={next} replace />;

  const enter = async (email: string, password: string) => {
    await startSession(await post<{ accessToken: string; refreshToken: string }>('/api/sessions', { email, password }));
    qc.clear(); // nada da tentativa anterior (ex.: o 401 do /api/me) sobrevive
    navigate(next, { replace: true });
  };

  return (
    <div className="flex min-h-full items-center justify-center p-4">
      <Card className="w-full max-w-sm p-6 sm:p-8">
        <div className="mb-6 flex items-center gap-2.5">
          <ArktallMark className="size-7 text-brand-light" />
          <span className="text-lg font-semibold tracking-tight">Arktall</span>
        </div>
        <div role="tablist" className="mb-6 grid grid-cols-2 gap-1 rounded-select bg-bg p-1">
          {(['login', 'signup'] as const).map((m) => (
            <button
              key={m}
              type="button"
              role="tab"
              aria-selected={mode === m}
              onClick={() => setMode(m)}
              className={cn(
                'h-8 rounded-select text-item font-medium outline-none focus-visible:ring-2 focus-visible:ring-brand',
                mode === m ? 'bg-surface text-text shadow-sm' : 'text-muted hover:text-text',
              )}
            >
              {m === 'login' ? 'Entrar' : 'Criar conta'}
            </button>
          ))}
        </div>
        {error && <FormError message={EXTERNAL_ERRORS[error] ?? EXTERNAL_ERRORS.falhou} />}
        <ExternalProviders next={next} />
        {mode === 'login' ? <Login onEnter={enter} /> : <SignUp onEnter={enter} />}
      </Card>
    </div>
  );
}

function Login({ onEnter }: { onEnter: (email: string, password: string) => Promise<void> }) {
  const { register, handleSubmit, formState, setError } = useForm<LoginForm>({ resolver: zodResolver(loginSchema) });
  const { errors, isSubmitting } = formState;
  const submit = handleSubmit(async ({ email, password }) => {
    try {
      await onEnter(email, password);
    } catch (e) {
      setError('root', { message: (e as Error).message });
    }
  });
  return (
    <form onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Field label="E-mail" error={errors.email?.message}>
        <Input id="login-email" type="email" autoComplete="email" autoFocus aria-invalid={!!errors.email} {...register('email')} />
      </Field>
      <Field label="Senha" error={errors.password?.message}>
        <Input id="login-password" type="password" autoComplete="current-password" aria-invalid={!!errors.password} {...register('password')} />
      </Field>
      <FormError message={errors.root?.message} />
      <Button type="submit" className="mt-1 w-full" disabled={isSubmitting}>
        {isSubmitting && <Loader2 className="size-4 animate-spin" />} Entrar
      </Button>
    </form>
  );
}

function SignUp({ onEnter }: { onEnter: (email: string, password: string) => Promise<void> }) {
  const { register, handleSubmit, formState, setError } = useForm<SignUpForm>({ resolver: zodResolver(signUpSchema) });
  const { errors, isSubmitting } = formState;
  const submit = handleSubmit(async (data) => {
    try {
      await post('/api/persons', data);
      await onEnter(data.email, data.password);
    } catch (e) {
      setError('root', { message: (e as Error).message });
    }
  });
  return (
    <form onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Field label="Nome" error={errors.name?.message}>
        <Input id="signup-name" autoComplete="name" autoFocus aria-invalid={!!errors.name} {...register('name')} />
      </Field>
      <Field label="E-mail" hint="Se você recebeu um convite, use o mesmo e-mail dele." error={errors.email?.message}>
        <Input id="signup-email" type="email" autoComplete="email" aria-invalid={!!errors.email} {...register('email')} />
      </Field>
      <Field label="Senha" hint="Pelo menos 8 caracteres." error={errors.password?.message}>
        <Input id="signup-password" type="password" autoComplete="new-password" aria-invalid={!!errors.password} {...register('password')} />
      </Field>
      <FormError message={errors.root?.message} />
      <Button type="submit" className="mt-1 w-full" disabled={isSubmitting}>
        {isSubmitting && <Loader2 className="size-4 animate-spin" />} Criar conta e entrar
      </Button>
    </form>
  );
}

const EXTERNAL_ERRORS: Record<string, string> = {
  'email-nao-verificado': 'O provedor não confirmou o seu e-mail. Entre com e-mail e senha.',
  falhou: 'Não foi possível entrar pelo provedor. Tente de novo ou use e-mail e senha.',
};

const PROVIDERS: Record<string, { label: string; logo: ReactNode }> = {
  google: {
    label: 'Entrar com Google',
    logo: (
      <svg viewBox="0 0 48 48" className="size-4" aria-hidden>
        <path fill="#FFC107" d="M43.6 20.5H42V20H24v8h11.3C33.7 32.7 29.2 36 24 36c-6.6 0-12-5.4-12-12s5.4-12 12-12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 12.9 4 4 12.9 4 24s8.9 20 20 20 20-8.9 20-20c0-1.3-.1-2.4-.4-3.5z" />
        <path fill="#FF3D00" d="m6.3 14.7 6.6 4.8C14.7 15.1 19 12 24 12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 16.3 4 9.7 8.3 6.3 14.7z" />
        <path fill="#4CAF50" d="M24 44c5.2 0 9.9-2 13.4-5.2l-6.2-5.2C29.2 35.1 26.7 36 24 36c-5.2 0-9.6-3.3-11.3-8l-6.5 5C9.5 39.6 16.2 44 24 44z" />
        <path fill="#1976D2" d="M43.6 20.5H42V20H24v8h11.3c-.8 2.2-2.2 4.2-4.1 5.6l6.2 5.2C37 39.2 44 34 44 24c0-1.3-.1-2.4-.4-3.5z" />
      </svg>
    ),
  },
  microsoft: {
    label: 'Entrar com Microsoft',
    logo: (
      <svg viewBox="0 0 21 21" className="size-4" aria-hidden>
        <path fill="#F25022" d="M1 1h9v9H1z" />
        <path fill="#7FBA00" d="M11 1h9v9h-9z" />
        <path fill="#00A4EF" d="M1 11h9v9H1z" />
        <path fill="#FFB900" d="M11 11h9v9h-9z" />
      </svg>
    ),
  },
};

/** Botões só dos provedores configurados no backend (DEC-RH-81). A ida é uma navegação de página inteira. */
function ExternalProviders({ next }: { next: string }) {
  const { data } = useQuery({
    queryKey: ['login-providers'],
    queryFn: async () => {
      const res = await fetch(`${API_URL}/api/sessions/providers`);
      return res.ok ? ((await res.json()) as { providers: string[] }).providers : [];
    },
    staleTime: Infinity,
  });
  const providers = (data ?? []).filter((p) => p in PROVIDERS);
  if (providers.length === 0) return null;
  return (
    <div className="mb-5 flex flex-col gap-2">
      {providers.map((p) => (
        <Button
          key={p}
          type="button"
          variant="outline"
          className="w-full"
          onClick={() => {
            rememberNext(next);
            window.location.assign(`${API_URL}/oauth2/authorization/${p}`);
          }}
        >
          {PROVIDERS[p].logo} {PROVIDERS[p].label}
        </Button>
      ))}
      <div className="mt-3 flex items-center gap-3 text-xs text-muted">
        <span className="h-px flex-1 bg-border" /> ou com e-mail <span className="h-px flex-1 bg-border" />
      </div>
    </div>
  );
}

function FormError({ message }: { message?: string }) {
  if (!message) return null;
  return (
    <p className="rounded-field border border-warning/40 bg-warning/10 px-3 py-2 text-sm text-warning" role="alert">
      {message}
    </p>
  );
}
