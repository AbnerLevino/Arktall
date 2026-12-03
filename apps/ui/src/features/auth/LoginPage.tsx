import { zodResolver } from '@hookform/resolvers/zod';
import { useQueryClient } from '@tanstack/react-query';
import { Loader2 } from 'lucide-react';
import { useState } from 'react';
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

function FormError({ message }: { message?: string }) {
  if (!message) return null;
  return (
    <p className="rounded-field border border-warning/40 bg-warning/10 px-3 py-2 text-sm text-warning" role="alert">
      {message}
    </p>
  );
}

/** Só caminhos internos: `?next=https://outro-site` viraria um redirecionamento aberto. */
function safeNext(raw: string | null): string {
  return raw && raw.startsWith('/') && !raw.startsWith('//') ? raw : '/';
}

