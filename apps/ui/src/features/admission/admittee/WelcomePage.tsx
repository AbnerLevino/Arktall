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
import { admitteeStatusLabel, dateBR, sectionLabel, whenLabel } from '../labels';
import { admitteeCanEdit, missingToSubmit, sectionProgress } from '../logic';
import { ItemCard, type ItemActions } from './ItemCard';

/**
 * "Boas-vindas" do admitido (ADMISSAO-TECNICO §5.2): mobile first, por seções, cada uma dizendo por que pede o que
 * pede. Fica fora da casca da área de trabalho: quem ainda não foi contratado não vê apps da empresa.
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
    pendingItemId: pendingItem,
    errorItemId: errorItem?.id ?? null,
    error: errorItem?.message ?? null,
    savedItemId: savedItem,
  };

  const first = me.data ? displayName(me.data.person).split(' ')[0] : '';
  return (
    <div className="h-full overflow-y-auto">
      <div className="mx-auto max-w-xl px-4 pb-32 pt-6 sm:px-6 sm:pt-10">
        <header className="mb-6">
          <p className="text-xs font-medium uppercase tracking-wider text-brand-light">{company ? companyName(company) : ''}</p>
          <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">Boas-vindas, {first}!</h1>
          <p className="mt-2 flex items-center gap-1.5 text-sm text-muted">
            <CalendarDays className="size-4" /> Você começa {whenLabel(a.startDate)}
            {whenLabel(a.startDate).startsWith('em ') ? '' : ` (${dateBR(a.startDate)})`}
            {a.jobTitle ? ` como ${a.jobTitle}` : ''}.
          </p>
        </header>

        <Card className={cn('mb-6 p-4', a.status === 'RETURNED' && 'border-warning/40', a.status === 'CONCLUDED' && 'border-ok/40')} data-testid="admission-status">
          <p className="text-sm font-medium">{admitteeStatusLabel[a.status]}</p>
          {a.status === 'CANCELLED' && a.cancelReason && <p className="mt-1 text-xs text-muted">{a.cancelReason}</p>}
          {a.status !== 'CANCELLED' && (
            <>
              <ProgressBar className="mt-3" done={doneMine} total={allMine.length} tone={a.status === 'CONCLUDED' ? 'ok' : a.status === 'RETURNED' ? 'warning' : 'brand'} />
              <p className="mt-1.5 text-xs text-muted">
                {doneMine} de {allMine.length} itens com você
              </p>
            </>
          )}
        </Card>

        <div className="space-y-6">
          {a.sections.map((s) => {
            const p = sectionProgress(s);
            return (
              <section key={s.section} aria-labelledby={`sec-${s.section}`}>
                <div className="mb-2 flex items-end justify-between gap-3">
                  <div>
                    <h2 id={`sec-${s.section}`} className="font-semibold">
                      {sectionLabel[s.section].title}
                    </h2>
                    <p className="text-xs text-muted">{sectionLabel[s.section].why}</p>
                  </div>
                  {p.total > 0 && (
                    <span className={cn('text-xs', p.hasReturned ? 'text-warning' : p.done === p.total ? 'text-ok' : 'text-muted')}>
                      {p.done}/{p.total}
                    </span>
                  )}
                </div>
                <ul className="space-y-2">
                  {s.items.map((item) => (
                    <ItemCard key={item.id} item={item} admission={a} companyId={companyId} record={record.data} editable={editable} actions={actions} />
                  ))}
                </ul>
              </section>
            );
          })}
        </div>
      </div>

      {editable && (
        <div className="fixed inset-x-0 bottom-0 border-t border-border bg-surface/95 backdrop-blur">
          <div className="mx-auto flex max-w-xl items-center justify-between gap-3 px-4 py-3 sm:px-6">
            <p className="min-w-0 text-xs text-muted">
              {missing.length === 0
                ? 'Tudo preenchido. Envie para o RH revisar.'
                : `Falta${missing.length > 1 ? 'm' : ''} ${missing.length} ${missing.length > 1 ? 'itens obrigatórios' : 'item obrigatório'}.`}
              {act.submit.error && <span className="block text-warning">{act.submit.error.message}</span>}
            </p>
            <Button disabled={missing.length > 0 || act.submit.isPending} onClick={() => act.submit.mutate()}>
              {act.submit.isPending ? <Loader2 className="size-4 animate-spin" /> : <Send className="size-4" />}
              {a.status === 'RETURNED' ? 'Reenviar' : 'Enviar para o RH'}
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}
