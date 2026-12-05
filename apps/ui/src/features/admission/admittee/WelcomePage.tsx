import { CalendarDays, Loader2, Send } from 'lucide-react';
import { useState } from 'react';
import { Navigate, useParams } from 'react-router';
import { useMe } from '@/api/queries';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { cn } from '@/lib/cn';
import { companyName, displayName } from '@/shell/workspace';
import { useMyAdmission, useMyAdmissionActions, useMyRecord } from '../api';
import { ProgressBar } from '../components';
import { admitteeStatusLabel, dateBR, whenLabel } from '../labels';
import { JobCard } from '../JobProposal';
import { admitteeCanEdit, itemsIn, itemsProgress, missingToSubmit } from '../logic';
import { ItemCard, type ItemActions } from './ItemCard';

/**
 * "Boas-vindas" do admitido (ADMISSAO-TECNICO §5.2, DEC-RH-74): mobile first; a proposta da vaga no topo e os itens em
 * três grupos (dados, documentos, leitura), cada um dizendo por que pede o que pede. Fica fora da casca da área de trabalho: quem ainda não foi contratado não vê apps da empresa.
 */
export function WelcomePage() {
  const { companyId = '' } = useParams();
  const me = useMe();
  const admission = useMyAdmission(companyId);
  const record = useMyRecord(companyId);
  const act = useMyAdmissionActions(companyId);
  const [pendingItem, setPendingItem] = useState<string | null>(null);
  const [errorItem, setErrorItem] = useState<{ id: string; message: string } | null>(null);
  const [savedItem, setSavedItem] = useState<string | null>(null);

  const company = me.data?.companies.find((c) => c.companyId === companyId);
  if (me.isSuccess && !company) return <Navigate to="/" replace />;
  if (admission.isPending || me.isPending)
    return (
      <div className="flex h-full items-center justify-center text-sm text-muted">
        <Loader2 className="mr-2 size-4 animate-spin" /> Abrindo a sua admissão…
      </div>
    );
  if (admission.isError) return <div className="p-8 text-sm text-muted">{admission.error.message}</div>;

  const a = admission.data;
  const editable = admitteeCanEdit(a.status);
  const missing = missingToSubmit(a);
  const groups = [
    { key: 'dados', title: 'Seus dados', why: 'Para o contrato, o registro e o pagamento.', items: itemsIn(a, 'RECORD') },
    { key: 'documentos', title: 'Documentos para enviar', why: 'Comprovam o que você informou. Pode ser foto pela câmera do celular.', items: itemsIn(a, 'SENT') },
    { key: 'leitura', title: 'Para ler e confirmar', why: 'Documentos e orientações da empresa para você.', items: itemsIn(a, 'GENERATED', 'JOB') },
  ].filter((g) => g.items.length > 0);
  const allMine = a.sections.flatMap((s) => s.items).filter((i) => i.kind !== 'GENERATED_DOCUMENT');
  const doneMine = allMine.filter((i) => i.status !== 'PENDING' && i.status !== 'RETURNED').length;

  const track = <T,>(itemId: string, run: (cb: { onSuccess: () => void; onError: (e: Error) => void }) => T) => {
    setPendingItem(itemId);
    setErrorItem(null);
    setSavedItem(null);
    run({
      onSuccess: () => {
        setPendingItem(null);
        setSavedItem(itemId);
      },
      onError: (e) => {
        setPendingItem(null);
        setErrorItem({ id: itemId, message: e.message });
      },
    });
  };
  const actions: ItemActions = {
    saveForm: (itemId, body) => track(itemId, (cb) => act.saveForm.mutate({ itemId, body }, cb)),
    upload: (itemId, file) => track(itemId, (cb) => act.upload.mutate({ itemId, file }, cb)),
    acknowledge: (itemId) => track(itemId, (cb) => act.acknowledge.mutate(itemId, cb)),
    sign: (itemId) => track(itemId, (cb) => act.sign.mutate(itemId, cb)),
    pendingItemId: pendingItem,
    errorItemId: errorItem?.id ?? null,
    error: errorItem?.message ?? null,
    savedItemId: savedItem,
  };

  const first = me.data ? displayName(me.data.person).split(' ')[0] : '';
  const statusTone = a.status === 'CONCLUDED' ? 'ok' : a.status === 'RETURNED' ? 'warning' : 'brand';
  const missingText =
    missing.length === 0
      ? 'Tudo preenchido. Envie para o RH revisar.'
      : `Falta${missing.length > 1 ? 'm' : ''} ${missing.length} ${missing.length > 1 ? 'itens obrigatórios' : 'item obrigatório'}.`;
  const submitButton = (className?: string) => (
    <Button className={className} disabled={missing.length > 0 || act.submit.isPending} onClick={() => act.submit.mutate()}>
      {act.submit.isPending ? <Loader2 className="size-4 animate-spin" /> : <Send className="size-4" />}
      {a.status === 'RETURNED' ? 'Reenviar' : 'Enviar para o RH'}
    </Button>
  );
  const status = (className?: string, testId = 'admission-status') => (
    <Card className={cn('p-4', a.status === 'RETURNED' && 'border-warning/40', a.status === 'CONCLUDED' && 'border-ok/40', className)} data-testid={testId}>
      <p className="text-sm font-medium">{admitteeStatusLabel[a.status]}</p>
      {a.status === 'CANCELLED' && a.cancelReason && <p className="mt-1 text-xs text-muted">{a.cancelReason}</p>}
      {a.status !== 'CANCELLED' && (
        <>
          <ProgressBar className="mt-3" done={doneMine} total={allMine.length} tone={statusTone} />
          <p className="mt-1.5 text-xs text-muted">
            {doneMine} de {allMine.length} itens com você
          </p>
        </>
      )}
    </Card>
  );

  return (
    <div className="h-full overflow-y-auto">
      <div className="mx-auto max-w-xl px-4 pb-32 pt-6 sm:px-6 sm:pt-10 lg:max-w-6xl lg:px-10 lg:pb-16">
        <header className="mb-6 lg:mb-8">
          <p className="text-xs font-medium uppercase tracking-wider text-brand-light">{company ? companyName(company) : ''}</p>
          <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">Boas-vindas, {first}!</h1>
          <p className="mt-2 flex items-center gap-1.5 text-sm text-muted">
            <CalendarDays className="size-4" /> Você começa {whenLabel(a.startDate)}
            {whenLabel(a.startDate).startsWith('em ') ? '' : ` (${dateBR(a.startDate)})`}
            {a.jobTitle ? ` como ${a.jobTitle}` : ''}.
          </p>
        </header>

        <div className="mb-8 lg:mb-10">
          <JobCard a={a} />
        </div>

        {/* Celular: estado no topo e barra de envio fixa embaixo. Computador: painel à direita, na linha da primeira
            seção, fixo durante a rolagem, com o mapa das seções e o envio. */}
        <div className="lg:grid lg:grid-cols-[minmax(0,1fr)_19rem] lg:items-start lg:gap-10">
          <div>
            {status('mb-6 lg:hidden', 'admission-status-mobile')}
            <div className="space-y-6 lg:space-y-8">
              {groups.map((g) => {
                const p = itemsProgress(g.items);
                return (
                  <section key={g.key} id={`grp-${g.key}`} aria-labelledby={`grp-title-${g.key}`} className="scroll-mt-6">
                    <div className="mb-3 flex items-end justify-between gap-3">
                      <div>
                        <h2 id={`grp-title-${g.key}`} className="font-semibold lg:text-lg">
                          {g.title}
                        </h2>
                        <p className="text-xs text-muted">{g.why}</p>
                      </div>
                      {p.total > 0 && (
                        <span className={cn('text-xs lg:hidden', p.hasReturned ? 'text-warning' : p.done === p.total ? 'text-ok' : 'text-muted')}>
                          {p.done}/{p.total}
                        </span>
                      )}
                    </div>
                    <ul className="divide-y divide-border overflow-hidden rounded-card border border-border bg-surface shadow-xs">
                      {g.items.map((item) => (
                        <ItemCard key={item.id} item={item} admission={a} companyId={companyId} record={record.data} editable={editable} actions={actions} />
                      ))}
                    </ul>
                  </section>
                );
              })}
            </div>
          </div>

          <aside className="hidden lg:sticky lg:top-6 lg:block" aria-label="Seu progresso">
            {status()}
            <Card className="mt-4 p-2">
              <nav aria-label="Seções">
                <ul>
                  {groups.map((g) => {
                    const p = itemsProgress(g.items);
                    const complete = p.total > 0 && p.done === p.total;
                    return (
                      <li key={g.key}>
                        <a
                          href={`#grp-${g.key}`}
                          onClick={(e) => {
                            e.preventDefault();
                            document.getElementById(`grp-${g.key}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
                          }}
                          className="flex items-center justify-between gap-3 rounded-item px-3 py-2 text-sm hover:bg-elevated"
                        >
                          <span className="flex items-center gap-2">
                            <span
                              className={cn(
                                'size-2 rounded-full',
                                p.hasReturned ? 'bg-warning' : complete ? 'bg-ok' : p.total === 0 ? 'bg-border' : 'bg-border-active',
                              )}
                            />
                            {g.title}
                          </span>
                          <span className={cn('text-xs', p.hasReturned ? 'text-warning' : complete ? 'text-ok' : 'text-muted')}>
                            {p.total > 0 ? `${p.done}/${p.total}` : 'RH'}
                          </span>
                        </a>
                      </li>
                    );
                  })}
                </ul>
              </nav>
            </Card>
            {editable && (
              <div className="mt-4">
                {submitButton('w-full')}
                <p className="mt-2 text-xs text-muted">{missingText}</p>
                {act.submit.error && <p className="mt-1 text-xs text-warning">{act.submit.error.message}</p>}
              </div>
            )}
          </aside>
        </div>
      </div>

      {editable && (
        <div className="fixed inset-x-0 bottom-0 border-t border-border bg-surface/95 backdrop-blur lg:hidden">
          <div className="mx-auto flex max-w-xl items-center justify-between gap-3 px-4 py-3 sm:px-6">
            <p className="min-w-0 text-xs text-muted">
              {missingText}
              {act.submit.error && <span className="block text-warning">{act.submit.error.message}</span>}
            </p>
            {submitButton()}
          </div>
        </div>
      )}
    </div>
  );
}
