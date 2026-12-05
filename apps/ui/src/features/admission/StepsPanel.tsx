import { CalendarClock, Check, FileCheck2, Loader2, Stethoscope, Upload } from 'lucide-react';
import { useRef, useState } from 'react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Field, Input } from '@/components/ui/field';
import { cn } from '@/lib/cn';
import type { useAdmissionActions } from './api';
import { dateBR, dateTimeBR } from './labels';
import type { AdmissionDetail } from './types';

// Etapas 3 a 5 na tela do RH (fatia 5): exame com resultado, assinaturas e registro com recibo. As travas são do
// servidor; aqui só mostramos o estado e as ações. Só aparece a etapa que o caminho devolve (DEC-RH-99).

type Actions = ReturnType<typeof useAdmissionActions>;

export function StepsPanel({ a, actions, busy }: { a: AdmissionDetail; actions: Actions; busy: boolean }) {
  const codes = new Set(a.journey.steps.map((s) => s.code));
  const items = a.sections.flatMap((s) => s.items);
  const aso = a.sections.find((s) => s.section === 'HEALTH')?.items[0] ?? null;
  const awaiting = items.filter((i) => i.awaitingSignature);
  const showExam = codes.has('MEDICAL_EXAM') && aso !== null && a.status !== 'CANCELLED';
  const showSign = codes.has('SIGNATURES') && awaiting.length > 0;
  const showRegistration = a.registration !== null && (a.status === 'WITH_ACCOUNTANT' || a.registration.status === 'DONE');
  if (!showExam && !showSign && !showRegistration) return null;
  return (
    <div className="grid gap-4 md:grid-cols-2" aria-label="Exame, assinaturas e registro">
      {showExam && <ExamCard a={a} actions={actions} busy={busy} asoSent={aso!.status === 'SUBMITTED' || aso!.status === 'APPROVED'} />}
      {showSign && (
        <Card className="p-5">
          <h3 className="flex items-center gap-2 font-semibold">
            <FileCheck2 className="size-4 text-muted" /> Assinaturas
          </h3>
          <p className="mt-2 text-sm text-muted">
            {awaiting.length === 1 ? '1 documento espera' : `${awaiting.length} documentos esperam`} o aceite de {a.inviteeName.split(' ')[0]} no Arktall:{' '}
            {awaiting.map((i) => i.label).join(', ')}. Se a assinatura for no papel, anexe a cópia assinada no item.
          </p>
        </Card>
      )}
      {showRegistration && <RegistrationCard a={a} actions={actions} busy={busy} />}
    </div>
  );
}

function ExamCard({ a, actions, busy, asoSent }: { a: AdmissionDetail; actions: Actions; busy: boolean; asoSent: boolean }) {
  const [clinic, setClinic] = useState(a.exam?.clinic ?? '');
  const [when, setWhen] = useState(a.exam?.scheduledAt ? a.exam.scheduledAt.slice(0, 16) : '');
  const open = a.status === 'AWAITING_ADMITTEE' || a.status === 'IN_REVIEW' || a.status === 'RETURNED';
  const result = a.exam?.result ?? null;
  return (
    <Card className={cn('p-5', result === 'UNFIT' && 'border-warning/40')}>
      <h3 className="flex items-center gap-2 font-semibold">
        <Stethoscope className="size-4 text-muted" /> Exame admissional
        {result && (
          <span className={cn('ml-auto rounded-full px-2 py-0.5 text-xs font-medium', result === 'FIT' ? 'bg-ok-soft text-ok' : 'bg-warning-soft text-warning')}>
            {result === 'FIT' ? 'Apto' : 'Inapto'}
          </span>
        )}
      </h3>
      <p className="mt-1 text-xs text-muted">NR-7: ninguém assina sem ASO apto. A pessoa ou o RH anexam o ASO; o resultado é registrado aqui.</p>
      {a.exam?.scheduledAt && (
        <p className="mt-3 flex items-center gap-1.5 text-sm">
          <CalendarClock className="size-4 text-muted" /> {dateTimeBR(a.exam.scheduledAt)}
          {a.exam.clinic && <span className="text-muted">· {a.exam.clinic}</span>}
        </p>
      )}
      {open && (
        <>
          <div className="mt-3 grid gap-3 sm:grid-cols-[1fr_12rem_auto] sm:items-end">
            <Field label="Clínica">
              <Input value={clinic} onChange={(e) => setClinic(e.target.value)} placeholder="Nome da clínica" />
            </Field>
            <Field label="Data e hora">
              <Input type="datetime-local" value={when} onChange={(e) => setWhen(e.target.value)} />
            </Field>
            <Button
              variant="outline"
              disabled={busy}
              onClick={() => actions.scheduleExam.mutate({ clinic: clinic.trim() || null, scheduledAt: when ? new Date(when).toISOString() : null })}
            >
              Agendar
            </Button>
          </div>
          <div className="mt-4 flex flex-wrap items-center gap-2 border-t border-border pt-3">
            <span className="text-sm text-muted">{asoSent ? 'ASO recebido. Resultado:' : 'O resultado entra depois que o ASO chegar.'}</span>
            <Button size="sm" disabled={busy || !asoSent} onClick={() => actions.examResult.mutate({ result: 'FIT' })}>
              <Check className="size-3.5" /> Apto
            </Button>
            <Button size="sm" variant="outline" disabled={busy || !asoSent} onClick={() => actions.examResult.mutate({ result: 'UNFIT' })}>
              Inapto
            </Button>
          </div>
        </>
      )}
    </Card>
  );
}

function RegistrationCard({ a, actions, busy }: { a: AdmissionDetail; actions: Actions; busy: boolean }) {
  const r = a.registration!;
  const input = useRef<HTMLInputElement>(null);
  const done = r.status === 'DONE';
  const late = !done && r.dueDate !== null && r.dueDate < new Date().toISOString().slice(0, 10);
  return (
    <Card className={cn('p-5', late && 'border-warning/40')}>
      <h3 className="flex items-center gap-2 font-semibold">
        <FileCheck2 className="size-4 text-muted" /> Registro {r.event}
        <span className={cn('ml-auto rounded-full px-2 py-0.5 text-xs font-medium', done ? 'bg-ok-soft text-ok' : late ? 'bg-warning-soft text-warning' : 'bg-elevated text-muted')}>
          {done ? 'Recibo recebido' : late ? 'Prazo vencido' : 'Com o contador'}
        </span>
      </h3>
      <p className="mt-2 text-sm text-muted">
        {done
          ? `Recibo anexado em ${dateTimeBR(r.receivedAt!)}.`
          : `O contador registra e devolve o recibo${r.dueDate ? ` — prazo legal: ${dateBR(r.dueDate)}` : ''}. Quando chegar, anexe aqui para concluir.`}
      </p>
      {!done && (
        <>
          <Button className="mt-3" variant="outline" disabled={busy} onClick={() => input.current?.click()}>
            {actions.registrationReceipt.isPending ? <Loader2 className="size-4 animate-spin" /> : <Upload className="size-4" />} Anexar recibo
          </Button>
          <input
            ref={input}
            type="file"
            accept="application/pdf,image/jpeg,image/png"
            hidden
            data-testid="registration-receipt"
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) actions.registrationReceipt.mutate(f);
              e.target.value = '';
            }}
          />
        </>
      )}
    </Card>
  );
}
