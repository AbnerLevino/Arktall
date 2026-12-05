import { ArrowLeft, ArrowRight, Check, Copy, Link2, Loader2, Plus, Trash2, Users } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { Link, useNavigate } from 'react-router';
import { useDepartments, useMembers } from '@/api/queries';
import type { EmploymentType, MembershipRole } from '@/api/types';
import { WizardPage } from '@/components/page/PageTypes';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Field, Input, Select, Textarea } from '@/components/ui/field';
import { cn } from '@/lib/cn';
import { roleLabel, useCompanyWorkspace } from '@/shell/workspace';
import { useCombos, useCreateJobPosition, useJobPositions, useStartAdmission, useStartGroup } from './api';
import { stepLabel } from './journey/labels';
import { dateBR, employmentTypeLabel, jobLevelLabel, money, requiresEndDate } from './labels';
import type { ComboResponse, GroupTerms, JobLevel, StartedResponse } from './types';

// Nova admissão (fatia 3, DEC-RH-100/101): escolhe o combo do contrato, define os termos uma vez e aplica a uma
// pessoa ou a uma turma. O backend confere tudo de novo.

const STEPS = ['Contrato', 'Termos', 'Lotação', 'Pessoas', 'Revisão'];

const HINT: Record<EmploymentType, string> = {
  CLT: 'Prazo indeterminado',
  CLT_TRIAL: 'Até 90 dias',
  CLT_FIXED_TERM: 'Até 2 anos',
  INTERN: 'Lei 11.788, sem vínculo',
  APPRENTICE: '14 a 24 anos',
  CONTRACTOR: 'Contrato com a empresa dele',
  TEMPORARY: 'Pela agência',
};

interface Person {
  name: string;
  email: string;
  startDate: string;
}

interface Draft {
  employmentType: EmploymentType | null;
  role: MembershipRole;
  jobPositionId: string;
  jobLevel: JobLevel | '';
  jobTitle: string;
  salaryAmount: string;
  weeklyHours: string;
  contractValue: string;
  startDate: string;
  endDate: string;
  departmentId: string;
  managerMembershipId: string;
  firstDayNotes: string;
  groupName: string;
  people: Person[];
}

const emptyPerson = (): Person => ({ name: '', email: '', startDate: '' });

const empty: Draft = {
  employmentType: null,
  role: 'MEMBER',
  jobPositionId: '',
  jobLevel: '',
  jobTitle: '',
  salaryAmount: '',
  weeklyHours: '40',
  contractValue: '',
  startDate: '',
  endDate: '',
  departmentId: '',
  managerMembershipId: '',
  firstDayNotes: '',
  groupName: '',
  people: [emptyPerson()],
};

const num = (s: string) => (s.trim() === '' ? null : Number(s.replace(',', '.')));
const EMAIL = /^\S+@\S+\.\S+$/;

const plusDays = (iso: string, days: number) => {
  const d = new Date(`${iso}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() + days);
  return d.toISOString().slice(0, 10);
};

/** Fim padrão do contrato a partir do combo: a experiência termina no último dia do primeiro período. */
const defaultEnd = (combo: ComboResponse | undefined, start: string) =>
  combo?.employmentType === 'CLT_TRIAL' && combo.trialFirstDays && start ? plusDays(start, combo.trialFirstDays - 1) : '';

type Result = { kind: 'one'; started: StartedResponse } | { kind: 'group'; name: string; started: StartedResponse[] };

export function NewAdmissionPage() {
  const { company, role } = useCompanyWorkspace();
  const companyId = company.companyId;
  const navigate = useNavigate();
  const [step, setStep] = useState(0);
  const [d, setD] = useState<Draft>(empty);
  const [result, setResult] = useState<Result | null>(null);
  const combos = useCombos(companyId);
  const departments = useDepartments(companyId);
  const members = useMembers(companyId, true);
  const startOne = useStartAdmission(companyId);
  const startGroup = useStartGroup(companyId);
  const set = <K extends keyof Draft>(k: K, v: Draft[K]) => setD((x) => ({ ...x, [k]: v }));

  const combo = combos.data?.find((c) => c.employmentType === d.employmentType);
  const type = d.employmentType;
  const pj = type === 'CONTRACTOR';
  const needsEnd = type ? requiresEndDate(type) : false;
  const group = d.people.length > 1;
  const people = d.people.map((p) => ({ ...p, name: p.name.trim(), email: p.email.trim() }));
  const emails = people.map((p) => p.email.toLowerCase());

  const stepError = [
    !type ? 'Escolha o tipo de contrato.' : null,
    !d.startDate
      ? 'Informe a data de início.'
      : needsEnd && !d.endDate
        ? 'Esse tipo de contrato exige a data de fim.'
        : d.endDate && d.endDate < d.startDate
          ? 'O fim não pode ser antes do início.'
          : null,
    null,
    people.some((p) => !p.name)
      ? 'Informe o nome de cada pessoa.'
      : people.some((p) => !EMAIL.test(p.email))
        ? 'Confira os e-mails.'
        : new Set(emails).size < emails.length
          ? 'Há e-mails repetidos.'
          : group && !d.groupName.trim()
            ? 'Dê um nome à turma (ex.: Devs de janeiro).'
            : null,
    null,
  ][step];

  if (result) return <Started result={result} companyId={companyId} onAnother={() => (setResult(null), setD(empty), setStep(0))} />;

  const managers = (members.data ?? []).filter((m) => m.membership.type === 'EMPLOYEE' && m.membership.endDate === null && m.membership.role !== 'MEMBER');
  const deptName = departments.data?.find((x) => x.id === d.departmentId)?.name;
  const managerName = managers.find((m) => m.membership.id === d.managerMembershipId)?.name;
  const pending = startOne.isPending || startGroup.isPending;
  const error = startOne.error ?? startGroup.error;

  const terms = (): GroupTerms => ({
    role: d.role,
    employmentType: type!,
    jobTitle: d.jobPositionId ? null : d.jobTitle.trim() || null,
    jobPositionId: d.jobPositionId || null,
    jobLevel: d.jobLevel || null,
    salaryAmount: pj ? null : num(d.salaryAmount),
    weeklyHours: pj ? null : num(d.weeklyHours),
    contractValue: pj ? num(d.contractValue) : null,
    startDate: d.startDate,
    endDate: d.endDate || null,
    departmentId: d.departmentId || null,
    managerMembershipId: d.managerMembershipId || null,
    firstDayNotes: d.firstDayNotes.trim() || null,
  });

  const submit = () => {
    if (group) {
      startGroup.mutate(
        { name: d.groupName.trim(), terms: terms(), people: people.map((p) => ({ name: p.name, email: p.email, startDate: p.startDate || null })) },
        { onSuccess: (r) => setResult({ kind: 'group', name: r.name, started: r.admissions }) },
      );
    } else {
      startOne.mutate({ ...terms(), inviteeName: people[0].name, inviteeEmail: people[0].email }, { onSuccess: (r) => setResult({ kind: 'one', started: r }) });
    }
  };

  return (
    <WizardPage
      back={{ to: `/c/${companyId}/rh/admissoes`, label: 'Admissões' }}
      title="Nova admissão"
      description="Escolha o contrato: o combo dele já traz as etapas, os documentos e os prazos. Os termos valem para uma pessoa ou para uma turma."
      steps={STEPS}
      current={step}
      footer={
        <>
          <Button variant="ghost" onClick={() => (step === 0 ? navigate(-1) : setStep(step - 1))}>
            <ArrowLeft className="size-4" /> {step === 0 ? 'Cancelar' : 'Voltar'}
          </Button>
          <div className="flex items-center gap-3">
            {(stepError || error) && <p className="text-sm text-warning">{stepError ?? error?.message}</p>}
            {step < STEPS.length - 1 ? (
              <Button disabled={!!stepError} onClick={() => setStep(step + 1)}>
                Continuar <ArrowRight className="size-4" />
              </Button>
            ) : (
              <Button disabled={pending} onClick={submit}>
                {pending && <Loader2 className="size-4 animate-spin" />} {group ? `Iniciar ${people.length} admissões` : 'Iniciar admissão'}
              </Button>
            )}
          </div>
        </>
      }
    >
      {step === 0 && (
        <ComboChoice
          combos={combos.data}
          loading={combos.isPending}
          value={type}
          onChange={(c) =>
            setD((x) => ({ ...x, employmentType: c.employmentType, endDate: defaultEnd(c, x.startDate) || (x.employmentType === c.employmentType ? x.endDate : '') }))
          }
        />
      )}

      {step === 1 && type && (
        <Card className="grid gap-5 p-6">
          <PositionPicker companyId={companyId} pj={pj} d={d} set={set} />
          {pj ? (
            <Field label="Valor mensal do contrato (R$)" hint="PJ não tem salário: é o valor da prestação de serviços.">
              <Input inputMode="decimal" value={d.contractValue} onChange={(e) => set('contractValue', e.target.value)} placeholder="0,00" />
            </Field>
          ) : (
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label={type === 'INTERN' ? 'Bolsa (R$)' : 'Salário (R$)'}>
                <Input inputMode="decimal" value={d.salaryAmount} onChange={(e) => set('salaryAmount', e.target.value)} placeholder="0,00" />
              </Field>
              <Field label="Jornada semanal (horas)">
                <Input inputMode="numeric" value={d.weeklyHours} onChange={(e) => set('weeklyHours', e.target.value)} />
              </Field>
            </div>
          )}
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Início" hint={group ? 'Numa turma, cada pessoa pode ter a sua data.' : undefined}>
              <Input
                type="date"
                value={d.startDate}
                onChange={(e) => {
                  const start = e.target.value;
                  setD((x) => ({ ...x, startDate: start, endDate: defaultEnd(combo, start) || x.endDate }));
                }}
              />
            </Field>
            <Field
              label={needsEnd ? 'Fim do contrato' : 'Fim (opcional)'}
              hint={type === 'CLT_TRIAL' && combo?.trialFirstDays ? `Padrão da empresa: ${combo.trialFirstDays} + ${combo.trialSecondDays ?? 0} dias.` : needsEnd ? 'A lei exige prazo para este tipo.' : undefined}
            >
              <Input type="date" value={d.endDate} onChange={(e) => set('endDate', e.target.value)} />
            </Field>
          </div>
          <Field label="Papel no Arktall depois de admitida" hint="O que a pessoa poderá fazer no sistema. Dá para mudar depois.">
            <Select value={d.role} onChange={(e) => set('role', e.target.value as MembershipRole)}>
              {(['MEMBER', 'MANAGER', 'HR', ...(role === 'ADMIN' ? (['ADMIN'] as const) : [])] as MembershipRole[]).map((r) => (
                <option key={r} value={r}>
                  {roleLabel[r]}
                </option>
              ))}
            </Select>
          </Field>
        </Card>
      )}

      {step === 2 && (
        <Card className="grid gap-4 p-6">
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
        </Card>
      )}

      {step === 3 && <PeopleStep d={d} set={set} />}

      {step === 4 && type && (
        <Card className="p-6">
          <dl className="grid gap-x-6 gap-y-3 text-sm sm:grid-cols-[10rem_1fr]">
            <Row k="Contrato">
              {employmentTypeLabel[type]}
              {combo && <span className="text-muted"> · {combo.steps.filter((s) => s.active).length} etapas, {combo.requirements.length} itens</span>}
            </Row>
            <Row k="Cargo">{positionText(d)}</Row>
            <Row k={pj ? 'Valor' : 'Remuneração'}>{pj ? money(num(d.contractValue)) : `${money(num(d.salaryAmount))} · ${d.weeklyHours || '—'} h/semana`}</Row>
            <Row k="Período">
              {dateBR(d.startDate)} {d.endDate ? `a ${dateBR(d.endDate)}` : '· sem data de fim'}
            </Row>
            <Row k="Lotação">
              {deptName ?? 'Sem departamento'}
              {managerName && ` · gestor ${managerName}`}
            </Row>
            <Row k={group ? `Turma (${people.length})` : 'Pessoa'}>
              {group && <span className="mb-1 block font-medium">{d.groupName}</span>}
              <ul className="space-y-0.5">
                {people.map((p) => (
                  <li key={p.email}>
                    {p.name} <span className="text-muted">· {p.email}{p.startDate && p.startDate !== d.startDate ? ` · início ${dateBR(p.startDate)}` : ''}</span>
                  </li>
                ))}
              </ul>
            </Row>
          </dl>
          <p className="mt-4 text-xs text-muted">
            {group
              ? 'Cada pessoa ganha a sua admissão e o seu link de convite (14 dias). Se alguém desistir, a turma segue. Ou todas nascem, ou nenhuma.'
              : 'Ao iniciar, o Arktall cria a lista do que pedir conforme o combo e um link de convite válido por 14 dias.'}
          </p>
        </Card>
      )}
    </WizardPage>
  );
}

function ComboChoice({ combos, loading, value, onChange }: { combos?: ComboResponse[]; loading: boolean; value: EmploymentType | null; onChange: (c: ComboResponse) => void }) {
  if (loading) return <Loader2 className="size-5 animate-spin text-muted" />;
  const enabled = (combos ?? []).filter((c) => c.enabled);
  const off = (combos ?? []).length - enabled.length;
  return (
    <div className="space-y-3">
      <div className="grid gap-3 sm:grid-cols-2">
        {enabled.map((c) => {
          const active = c.steps.filter((s) => s.active);
          return (
            <button
              key={c.employmentType}
              type="button"
              aria-pressed={value === c.employmentType}
              onClick={() => onChange(c)}
              className={cn('rounded-card border p-4 text-left transition-colors', value === c.employmentType ? 'border-brand bg-brand-soft' : 'border-border hover:border-border-active')}
            >
              <span className="flex items-baseline justify-between gap-2">
                <span className="font-medium">{employmentTypeLabel[c.employmentType]}</span>
                <span className="text-xs text-muted">{HINT[c.employmentType]}</span>
              </span>
              <span className="mt-2 block text-xs text-muted">{active.map((s) => stepLabel[s.code]).join(' → ')}</span>
              <span className="mt-1 block text-xs text-muted">{c.requirements.length} itens a coletar</span>
            </button>
          );
        })}
      </div>
      {off > 0 && <p className="text-xs text-muted">{off} tipo(s) desligado(s) em RH › Configurações.</p>}
    </div>
  );
}

function PositionPicker({ companyId, pj, d, set }: { companyId: string; pj: boolean; d: Draft; set: <K extends keyof Draft>(k: K, v: Draft[K]) => void }) {
  const positions = useJobPositions(companyId);
  const create = useCreateJobPosition(companyId);
  const [adding, setAdding] = useState(false);
  const [newName, setNewName] = useState('');
  const families = new Map<string, NonNullable<typeof positions.data>>();
  (positions.data ?? []).forEach((p) => families.set(p.family ?? 'Outros', [...(families.get(p.family ?? 'Outros') ?? []), p]));

  return (
    <div className="grid gap-4 sm:grid-cols-[minmax(0,1fr)_12rem]">
      <Field label={pj ? 'Cargo ou serviço' : 'Cargo'} hint={adding ? undefined : 'A lista vem de RH › Configurações › Cargos.'}>
        {adding ? (
          <div className="flex gap-2">
            <Input autoFocus value={newName} onChange={(e) => setNewName(e.target.value)} placeholder="Nome do cargo novo" />
            <Button
              variant="outline"
              disabled={!newName.trim() || create.isPending}
              onClick={() =>
                create.mutate(
                  { name: newName.trim(), family: null },
                  { onSuccess: (p) => (set('jobPositionId', p.id), setAdding(false), setNewName('')) },
                )
              }
            >
              Criar
            </Button>
          </div>
        ) : (
          <Select
            value={d.jobPositionId}
            onChange={(e) => (e.target.value === '__new' ? setAdding(true) : set('jobPositionId', e.target.value))}
            aria-label="Cargo"
          >
            <option value="">Sem cargo da lista</option>
            {[...families.entries()].flatMap(([fam, list]) =>
              list.map((p) => (
                <option key={p.id} value={p.id}>
                  {`${p.name} · ${fam}`}
                </option>
              )),
            )}
            <option value="__new">+ Novo cargo…</option>
          </Select>
        )}
        {create.error && <span className="mt-1 block text-xs text-warning">{create.error.message}</span>}
      </Field>
      <Field label="Nível">
        <Select value={d.jobLevel} onChange={(e) => set('jobLevel', e.target.value as JobLevel | '')} aria-label="Nível">
          <option value="">Sem nível</option>
          {(Object.keys(jobLevelLabel) as JobLevel[]).map((l) => (
            <option key={l} value={l}>
              {jobLevelLabel[l]}
            </option>
          ))}
        </Select>
      </Field>
      {!d.jobPositionId && !adding && (
        <Field label="Ou descreva" className="sm:col-span-2" hint="Texto livre, quando o cargo não está na lista.">
          <Input value={d.jobTitle} onChange={(e) => set('jobTitle', e.target.value)} placeholder={pj ? 'Ex.: Design de produto' : 'Ex.: Desenvolvedora backend'} />
        </Field>
      )}
    </div>
  );
}

function PeopleStep({ d, set }: { d: Draft; set: <K extends keyof Draft>(k: K, v: Draft[K]) => void }) {
  const group = d.people.length > 1;
  const update = (i: number, patch: Partial<Person>) => set('people', d.people.map((p, j) => (j === i ? { ...p, ...patch } : p)));
  return (
    <Card className="grid gap-4 p-6">
      {group && (
        <Field label="Nome da turma" hint="Cada pessoa tem a sua admissão; a turma ajuda a acompanhar todas juntas.">
          <Input value={d.groupName} onChange={(e) => set('groupName', e.target.value)} placeholder="Ex.: Devs de janeiro" />
        </Field>
      )}
      <ul className="space-y-3" aria-label="Pessoas">
        {d.people.map((p, i) => (
          <li key={i} className={cn('grid gap-3', group ? 'sm:grid-cols-[1fr_1fr_9.5rem_auto]' : 'sm:grid-cols-2')}>
            <Field label={group ? `Pessoa ${i + 1}` : 'Nome da pessoa'}>
              <Input value={p.name} onChange={(e) => update(i, { name: e.target.value })} placeholder="Como ela se chama" autoFocus={i === d.people.length - 1} />
            </Field>
            <Field label="E-mail" hint={i === 0 && !group ? 'O convite só vale para a conta com este e-mail.' : undefined}>
              <Input type="email" value={p.email} onChange={(e) => update(i, { email: e.target.value })} placeholder="nome@exemplo.com" />
            </Field>
            {group && (
              <>
                <Field label="Início próprio">
                  <Input type="date" value={p.startDate} onChange={(e) => update(i, { startDate: e.target.value })} />
                </Field>
                <Button variant="ghost" className="self-end" aria-label={`Tirar pessoa ${i + 1}`} onClick={() => set('people', d.people.filter((_, j) => j !== i))}>
                  <Trash2 className="size-4" />
                </Button>
              </>
            )}
          </li>
        ))}
      </ul>
      <div>
        <Button variant="outline" onClick={() => set('people', [...d.people, emptyPerson()])}>
          {group ? <Plus className="size-4" /> : <Users className="size-4" />} {group ? 'Mais uma pessoa' : 'Admitir várias pessoas (turma)'}
        </Button>
      </div>
    </Card>
  );
}

function positionText(d: Draft) {
  return [d.jobPositionId ? '(da lista)' : d.jobTitle || 'Sem cargo', d.jobLevel ? jobLevelLabel[d.jobLevel] : null].filter(Boolean).join(' · ');
}

function Row({ k, children }: { k: string; children: ReactNode }) {
  return (
    <>
      <dt className="text-muted">{k}</dt>
      <dd>{children}</dd>
    </>
  );
}

/** Depois de iniciar: os links, para o RH mandar por onde quiser (DEC-RH-67). */
function Started({ result, companyId, onAnother }: { result: Result; companyId: string; onAnother: () => void }) {
  const list = result.kind === 'one' ? [result.started] : result.started;
  const title = result.kind === 'one' ? `Admissão de ${result.started.admission.inviteeName} iniciada` : `Turma ${result.name} iniciada: ${list.length} admissões`;
  return (
    <div className="mx-auto max-w-3xl">
      <Card className="p-6">
        <span className="mb-4 flex size-10 items-center justify-center rounded-full bg-ok-soft text-ok">
          <Check className="size-5" />
        </span>
        <h1 className="text-xl font-semibold">{title}</h1>
        <p className="mt-1 text-sm text-muted">
          Envie cada link à pessoa pelo canal que preferir. Vale até {dateBR(list[0].inviteExpiresAt)} e só funciona para a conta com o e-mail informado.
        </p>
        <ul className="mt-5 space-y-3">
          {list.map((s) => (
            <InviteLine key={s.admission.id} started={s} companyId={companyId} showName={list.length > 1} />
          ))}
        </ul>
        <div className="mt-6 flex flex-wrap gap-2">
          {result.kind === 'one' && (
            <Link
              to={`/c/${companyId}/rh/admissoes/${result.started.admission.id}`}
              className="inline-flex h-9 items-center gap-2 rounded-button bg-brand px-4 text-sm font-medium text-brand-fg hover:opacity-90"
            >
              Acompanhar admissão
            </Link>
          )}
          <Button variant="ghost" onClick={onAnother}>
            Iniciar outra
          </Button>
        </div>
      </Card>
    </div>
  );
}

function InviteLine({ started, companyId, showName }: { started: StartedResponse; companyId: string; showName: boolean }) {
  const [copied, setCopied] = useState(false);
  return (
    <li>
      {showName && (
        <Link to={`/c/${companyId}/rh/admissoes/${started.admission.id}`} className="mb-1 block text-sm font-medium hover:underline">
          {started.admission.inviteeName}
        </Link>
      )}
      <div className="flex items-center gap-2 rounded-field border border-border bg-bg p-2 pl-3">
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
    </li>
  );
}
