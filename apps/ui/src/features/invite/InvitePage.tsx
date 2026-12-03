import { ArrowRight, Loader2, MailCheck } from 'lucide-react';
import { useQueryClient } from '@tanstack/react-query';
import { useNavigate, useParams } from 'react-router';
import { apiSend } from '@/api/client';
import { useMe } from '@/api/queries';
import { MOCKS_ENABLED } from '@/api/mode';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { dateBR } from '@/features/admission/labels';
import { useAcceptInvite, useInvitePreview } from '@/features/admission/api';
import { displayName } from '@/shell/workspace';
import { loginPath } from '@/features/auth/loginPath';

/**
 * Entrada do admitido pelo link (DEC-RH-67): mostra de qual empresa é o convite antes de qualquer coisa e, com a
 * pessoa logada, aceita e leva direto para a admissão. Forma provisória: o fundador quer uma entrada melhor depois.
 */
export function InvitePage() {
  const { token = '' } = useParams();
  const navigate = useNavigate();
  const preview = useInvitePreview(token);
  const me = useMe();
  const accept = useAcceptInvite();
  const qc = useQueryClient();

  return (
    <div className="flex min-h-full items-center justify-center p-4">
      <Card className="w-full max-w-md p-6 sm:p-8">
        {preview.isPending ? (
          <p className="flex items-center gap-2 text-sm text-muted">
            <Loader2 className="size-4 animate-spin" /> Conferindo o convite…
          </p>
        ) : preview.isError ? (
          <>
            <h1 className="text-xl font-semibold">Convite indisponível</h1>
            <p className="mt-2 text-sm text-muted">{preview.error.message}</p>
          </>
        ) : (
          <>
            <span className="mb-5 flex size-11 items-center justify-center rounded-full bg-brand-soft text-brand-light">
              <MailCheck className="size-5" />
            </span>
            <p className="text-xs font-medium uppercase tracking-wider text-brand-light">{preview.data.companyName}</p>
            <h1 className="mt-2 text-2xl font-semibold tracking-tight">
              {preview.data.inviteeName ? `${preview.data.inviteeName.split(' ')[0]}, você` : 'Você'} foi convidada(o) para a sua admissão
            </h1>
            <p className="mt-3 text-sm text-muted">
              Aqui você envia seus dados e documentos, pelo celular ou pelo computador, e acompanha cada etapa até o
              primeiro dia. O convite é para <b className="text-text">{preview.data.maskedEmail}</b> e vale até{' '}
              {dateBR(preview.data.expiresAt)}.
            </p>

            {me.data && (
              <p className="mt-5 rounded-field border border-border bg-bg px-3 py-2 text-xs text-muted">
                Entrando como <b className="text-text">{displayName(me.data.person)}</b> ({me.data.person.email})
              </p>
            )}
            {MOCKS_ENABLED && (
              <button
                type="button"
                className="mt-2 text-xs text-brand-light hover:underline"
                onClick={async () => {
                  await apiSend('POST', '/api/mock/invite-persona', { token });
                  accept.reset();
                  await qc.invalidateQueries();
                }}
              >
                Modo simulado: entrar como {preview.data.inviteeName ?? 'a pessoa convidada'} (conta com o e-mail do convite)
              </button>
            )}
            {accept.error && (
              <p className="mt-3 text-sm text-warning" role="alert">
                {accept.error.message}
              </p>
            )}
            {!MOCKS_ENABLED && !me.data && !me.isPending ? (
              <Button className="mt-6 w-full" onClick={() => navigate(loginPath(`/convite/${token}`))}>
                Entrar ou criar conta para aceitar <ArrowRight className="size-4" />
              </Button>
            ) : (
            <Button
              className="mt-6 w-full"
              disabled={accept.isPending || !me.data}
              onClick={() => accept.mutate(token, { onSuccess: (r) => navigate(`/c/${r.companyId}/admissao`, { replace: true }) })}
            >
              {accept.isPending ? <Loader2 className="size-4 animate-spin" /> : null} Aceitar e começar <ArrowRight className="size-4" />
            </Button>
            )}
          </>
        )}
      </Card>
    </div>
  );
}
