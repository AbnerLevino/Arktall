import { ArrowLeft, ArrowRight, Check, Copy, Link2, Loader2 } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { Link, useNavigate } from 'react-router';
import { useDepartments, useMembers } from '@/api/queries';
import type { EmploymentType, MembershipRole } from '@/api/types';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Field, Input, Select, Textarea } from '@/components/ui/field';
import { cn } from '@/lib/cn';
import { roleLabel, useCompanyWorkspace } from '@/shell/workspace';
import { useStartAdmission } from './api';
import { dateBR, employmentTypeLabel, money, requiresEndDate } from './labels';
import type { StartedResponse } from './types';

const STEPS = ['Pessoa', 'Contrato', 'Lotação', 'Revisão'] as const;

const TYPES: { value: EmploymentType; hint: string }[] = [
  { value: 'CLT', hint: 'Prazo indeterminado' },
  { value: 'CLT_TRIAL', hint: 'Até 90 dias' },
  { value: 'CLT_FIXED_TERM', hint: 'Até 2 anos' },
  { value: 'INTERN', hint: 'Lei 11.788, sem vínculo' },
  { value: 'APPRENTICE', hint: '14 a 24 anos' },
  { value: 'CONTRACTOR', hint: 'Contrato com a empresa dele' },
  { value: 'TEMPORARY', hint: 'Pela agência' },
];

interface Draft {
  inviteeName: string;
  inviteeEmail: string;
  role: MembershipRole;
  employmentType: EmploymentType;
  jobTitle: string;
  salaryAmount: string;
  weeklyHours: string;
  contractValue: string;
  startDate: string;
  endDate: string;
  departmentId: string;
  managerMembershipId: string;
  firstDayNotes: string;
}

const empty: Draft = {
  inviteeName: '',
  inviteeEmail: '',
  role: 'MEMBER',
  employmentType: 'CLT',
  jobTitle: '',
  salaryAmount: '',
  weeklyHours: '40',
  contractValue: '',
  startDate: '',
  endDate: '',
  departmentId: '',
  managerMembershipId: '',
  firstDayNotes: '',
};

const num = (s: string) => (s.trim() === '' ? null : Number(s.replace(',', '.')));

/** Assistente "Nova admissão" (ADMISSAO-TECNICO §4.1 passo 1). O backend confere tudo de novo. */
export function NewAdmissionPage() {
  const { company, role } = useCompanyWorkspace();
  const navigate = useNavigate();
  const [step, setStep] = useState(0);
  const [d, setD] = useState<Draft>(empty);
  const [started, setStarted] = useState<StartedResponse | null>(null);
  const departments = useDepartments(company.companyId);
  const members = useMembers(company.companyId, true);
  const start = useStartAdmission(company.companyId);
  const set = <K extends keyof Draft>(k: K, v: Draft[K]) => setD((x) => ({ ...x, [k]: v }));

  const pj = d.employmentType === 'CONTRACTOR';
  const needsEnd = requiresEndDate(d.employmentType);
  const stepError = [
    !d.inviteeName.trim() ? 'Informe o nome.' : !/^\S+@\S+\.\S+$/.test(d.inviteeEmail) ? 'Informe um e-mail válido.' : null,
    !d.startDate ? 'Informe a data de início.' : needsEnd && !d.endDate ? 'Esse tipo de contrato exige a data de fim.' : d.endDate && d.endDate < d.startDate ? 'O fim não pode ser antes do início.' : null,
    null,
    null,
  ][step];

  if (started) return <Started started={started} companyId={company.companyId} onAnother={() => { setStarted(null); setD(empty); setStep(0); }} />;

  const managers = (members.data ?? []).filter((m) => m.membership.type === 'EMPLOYEE' && m.membership.endDate === null && m.membership.role !== 'MEMBER');
  const deptName = departments.data?.find((x) => x.id === d.departmentId)?.name;
  const managerName = managers.find((m) => m.membership.id === d.managerMembershipId)?.name;

  return (
    <div className="max-w-2xl">
      <Link to={`/c/${company.companyId}/rh/admissoes`} className="mb-4 inline-flex items-center gap-1 text-sm text-muted hover:text-text">
        <ArrowLeft className="size-4" /> Admissões
      </Link>
      <h1 className="text-2xl font-semibold tracking-tight">Nova admissão</h1>
      <p className="mt-1 text-sm text-muted">Você define os termos; o Arktall monta o que pedir conforme o contrato e gera o convite.</p>

      <ol className="mt-6 mb-6 flex items-center gap-2 text-sm" aria-label="Etapas">
        {STEPS.map((label, i) => (
          <li key={label} className="flex items-center gap-2">
            <span
              className={cn(
                'flex size-6 items-center justify-center rounded-full text-xs font-semibold',
                i < step ? 'bg-ok-soft text-ok' : i === step ? 'bg-brand text-brand-fg' : 'bg-elevated text-muted',
              )}
            >
              {i < step ? <Check className="size-3.5" /> : i + 1}
            </span>
            <span className={cn(i === step ? 'font-medium' : 'text-muted', 'hidden sm:inline')}>{label}</span>
            {i < STEPS.length - 1 && <span className="mx-1 h-px w-6 bg-border" />}
          </li>
        ))}
      </ol>

      <Card className="p-6">
        {step === 0 && (
          <div className="grid gap-4">
            <Field label="Nome da pessoa">
              <Input value={d.inviteeName} onChange={(e) => set('inviteeName', e.target.value)} placeholder="Como ela se chama" autoFocus />
            </Field>
            <Field label="E-mail" hint="O convite só vale para a conta com este e-mail.">
              <Input type="email" value={d.inviteeEmail} onChange={(e) => set('inviteeEmail', e.target.value)} placeholder="nome@exemplo.com" />
            </Field>
            <Field label="Papel no Arktall depois de admitida" hint="O que a pessoa poderá fazer no sistema. Dá para mudar depois.">
              <Select value={d.role} onChange={(e) => set('role', e.target.value as MembershipRole)}>
                {(['MEMBER', 'MANAGER', 'HR', ...(role === 'ADMIN' ? (['ADMIN'] as const) : [])] as MembershipRole[]).map((r) => (
                  <option key={r} value={r}>
                    {roleLabel[r]}
                  </option>
                ))}
              </Select>
            </Field>
          </div>
        )}

        {step === 1 && (
          <div className="grid gap-5">
            <div>
              <p className="mb-2 text-xs font-medium text-muted">Tipo de contrato</p>
              <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
                {TYPES.map((t) => (
                  <button
                    key={t.value}
                    type="button"
                    onClick={() => set('employmentType', t.value)}
                    aria-pressed={d.employmentType === t.value}
                    className={cn(
                      'rounded-field border p-3 text-left transition-colors',
                      d.employmentType === t.value ? 'border-brand bg-brand-soft' : 'border-border hover:border-border-active',
                    )}
                  >
                    <span className="block text-sm font-medium">{employmentTypeLabel[t.value]}</span>
                    <span className="block text-xs text-muted">{t.hint}</span>
                  </button>
                ))}
              </div>
            </div>
            <Field label={pj ? 'Serviço contratado' : 'Cargo'}>
              <Input value={d.jobTitle} onChange={(e) => set('jobTitle', e.target.value)} placeholder={pj ? 'Ex.: Design de produto' : 'Ex.: Desenvolvedora backend'} />
            </Field>
            {pj ? (
              <Field label="Valor mensal do contrato (R$)" hint="PJ não tem salário: é o valor da prestação de serviços.">
                <Input inputMode="decimal" value={d.contractValue} onChange={(e) => set('contractValue', e.target.value)} placeholder="0,00" />
              </Field>
            ) : (
              <div className="grid gap-4 sm:grid-cols-2">
                <Field label={d.employmentType === 'INTERN' ? 'Bolsa (R$)' : 'Salário (R$)'}>
                  <Input inputMode="decimal" value={d.salaryAmount} onChange={(e) => set('salaryAmount', e.target.value)} placeholder="0,00" />
                </Field>
                <Field label="Jornada semanal (horas)">
                  <Input inputMode="numeric" value={d.weeklyHours} onChange={(e) => set('weeklyHours', e.target.value)} />
                </Field>
              </div>
            )}
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Início">
                <Input type="date" value={d.startDate} onChange={(e) => set('startDate', e.target.value)} />
              </Field>
              <Field label={needsEnd ? 'Fim do contrato' : 'Fim (opcional)'} hint={needsEnd ? 'A lei exige prazo para este tipo.' : undefined}>
                <Input type="date" value={d.endDate} onChange={(e) => set('endDate', e.target.value)} />
              </Field>
            </div>
          </div>
        )}

        {step === 2 && (
          <div className="grid gap-4">
            <Field label="Departamento">
              <Select value={d.departmentId} onChange={(e) => set('departmentId', e.target.value)}>
                <option value="">Sem departamento por enquanto</option>
                {departments.data?.map((x) => (
                  <option key={x.id} value={x.id}>
                    {x.name}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Gestor direto" hint="Ele recebe o aviso de que a pessoa vai chegar no time.">
              <Select value={d.managerMembershipId} onChange={(e) => set('managerMembershipId', e.target.value)}>
                <option value="">Definir depois</option>
                {managers.map((m) => (
                  <option key={m.membership.id} value={m.membership.id}>
                    {m.name}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Orientações do primeiro dia" hint="Aparecem para a pessoa na seção Primeiro dia.">
              <Textarea value={d.firstDayNotes} onChange={(e) => set('firstDayNotes', e.target.value)} placeholder="Horário, endereço, por quem chamar…" />
            </Field>
          </div>
        )}

        {step === 3 && (
          <dl className="grid gap-x-6 gap-y-3 text-sm sm:grid-cols-[10rem_1fr]">
            <Row k="Pessoa">
              {d.inviteeName} <span className="text-muted">· {d.inviteeEmail}</span>
            </Row>
            <Row k="Papel">{roleLabel[d.role]}</Row>
            <Row k="Contrato">
              {employmentTypeLabel[d.employmentType]}
              {d.jobTitle && ` · ${d.jobTitle}`}
            </Row>
            <Row k={pj ? 'Valor' : 'Remuneração'}>
              {pj ? money(num(d.contractValue)) : `${money(num(d.salaryAmount))} · ${d.weeklyHours || '—'} h/semana`}
            </Row>
            <Row k="Período">
              {dateBR(d.startDate)} {d.endDate ? `a ${dateBR(d.endDate)}` : '· sem data de fim'}
            </Row>
            <Row k="Lotação">
              {deptName ?? 'Sem departamento'}
              {managerName && ` · gestor ${managerName}`}
            </Row>
            <p className="text-xs text-muted sm:col-span-2">
              Ao iniciar, o Arktall cria a lista do que pedir para este tipo de contrato e um link de convite válido por 14 dias.
            </p>
          </dl>
        )}

        {(stepError || start.error) && <p className="mt-4 text-sm text-warning">{stepError ?? start.error?.message}</p>}

        <div className="mt-6 flex justify-between">
          <Button variant="ghost" onClick={() => (step === 0 ? navigate(-1) : setStep(step - 1))}>
            <ArrowLeft className="size-4" /> {step === 0 ? 'Cancelar' : 'Voltar'}
          </Button>
          {step < 3 ? (
            <Button disabled={!!stepError} onClick={() => setStep(step + 1)}>
              Continuar <ArrowRight className="size-4" />
            </Button>
          ) : (
            <Button
              disabled={start.isPending}
              onClick={() =>
                start.mutate(
                  {
                    inviteeName: d.inviteeName.trim(),
                    inviteeEmail: d.inviteeEmail.trim(),
                    role: d.role,
                    employmentType: d.employmentType,
                    jobTitle: d.jobTitle.trim() || null,
                    salaryAmount: pj ? null : num(d.salaryAmount),
                    weeklyHours: pj ? null : num(d.weeklyHours),
                    contractValue: pj ? num(d.contractValue) : null,
                    startDate: d.startDate,
                    endDate: d.endDate || null,
                    departmentId: d.departmentId || null,
                    managerMembershipId: d.managerMembershipId || null,
                    firstDayNotes: d.firstDayNotes.trim() || null,
                  },
                  { onSuccess: setStarted },
                )
              }
            >
              {start.isPending && <Loader2 className="size-4 animate-spin" />} Iniciar admissão
            </Button>
          )}
        </div>
      </Card>
    </div>
  );
}

function Row({ k, children }: { k: string; children: ReactNode }) {
  return (
    <>
      <dt className="text-muted">{k}</dt>
      <dd>{children}</dd>
    </>
  );
}

/** Depois de iniciar: o link do convite, para o RH mandar por onde quiser (DEC-RH-67). */
function Started({ started, companyId, onAnother }: { started: StartedResponse; companyId: string; onAnother: () => void }) {
  const [copied, setCopied] = useState(false);
  return (
    <div className="max-w-2xl">
      <Card className="p-6">
        <span className="mb-4 flex size-10 items-center justify-center rounded-full bg-ok-soft text-ok">
          <Check className="size-5" />
        </span>
        <h1 className="text-xl font-semibold">Admissão de {started.admission.inviteeName} iniciada</h1>
        <p className="mt-1 text-sm text-muted">
          Envie o link abaixo para {started.admission.inviteeName.split(' ')[0]} pelo canal que preferir. Ele vale até{' '}
          {dateBR(started.inviteExpiresAt)} e só funciona para a conta com o e-mail informado.
        </p>
        <div className="mt-5 flex items-center gap-2 rounded-field border border-border bg-bg p-2 pl-3">
          <Link2 className="size-4 shrink-0 text-muted" />
          <code className="min-w-0 flex-1 truncate text-xs" data-testid="invite-link">
            {started.inviteLink}
          </code>
          <Button
            size="sm"
            variant="outline"
            onClick={async () => {
              await navigator.clipboard?.writeText(started.inviteLink).catch(() => undefined);
              setCopied(true);
            }}
          >
            {copied ? <Check className="size-4" /> : <Copy className="size-4" />} {copied ? 'Copiado' : 'Copiar'}
          </Button>
        </div>
        <div className="mt-6 flex flex-wrap gap-2">
          <Link
            to={`/c/${companyId}/rh/admissoes/${started.admission.id}`}
            className="inline-flex h-9 items-center gap-2 rounded-button bg-brand px-4 text-sm font-medium text-brand-fg hover:opacity-90"
          >
            Acompanhar admissão
          </Link>
          <Button variant="ghost" onClick={onAnother}>
            Iniciar outra
          </Button>
        </div>
      </Card>
    </div>
  );
}
