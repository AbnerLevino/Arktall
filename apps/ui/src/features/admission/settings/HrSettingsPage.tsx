import { Loader2, Lock, Plus } from 'lucide-react';
import { useState } from 'react';
import { SettingsPage } from '@/components/page/PageTypes';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Field, Input } from '@/components/ui/field';
import { cn } from '@/lib/cn';
import { useCompanyWorkspace } from '@/shell/workspace';
import { useCombos, useCreateJobPosition, useJobPositions, useUpdateCombo } from '../api';
import { stepLabel } from '../journey/labels';
import { employmentTypeLabel } from '../labels';
import type { ComboResponse, ComboStep, UpdateComboRequest } from '../types';

const POSITIONS = 'POSITIONS';

/**
 * RH › Configurações (tipo de página Configuração, DEC-RH-109): os combos de contrato (DEC-RH-100) — o pacote pronto
 * de cada tipo, com a política da empresa por cima — e os cargos do dropdown da admissão.
 */
export function HrSettingsPage() {
  const { company } = useCompanyWorkspace();
  const combos = useCombos(company.companyId);
  const [section, setSection] = useState<string>('CLT');

  const sections = [
    ...(combos.data ?? []).map((c) => ({
      id: c.employmentType,
      label: `${employmentTypeLabel[c.employmentType]}${c.enabled ? '' : ' · desligado'}`,
    })),
    { id: POSITIONS, label: 'Cargos' },
  ];
  const combo = combos.data?.find((c) => c.employmentType === section);

  return (
    <SettingsPage
      title="Configurações do RH"
      description="Cada tipo de contrato vem com um combo pronto: etapas, documentos e prazos da lei. A empresa liga os que usa e ajusta só a política dela."
      sections={sections}
      current={section}
      onSelect={setSection}
    >
      {combos.isPending && <Loader2 className="size-5 animate-spin text-muted" />}
      {combos.isError && <p className="text-sm text-muted">{combos.error.message}</p>}
      {section === POSITIONS ? <Positions companyId={company.companyId} /> : combo && <ComboPanel companyId={company.companyId} combo={combo} />}
    </SettingsPage>
  );
}

function ComboPanel({ companyId, combo }: { companyId: string; combo: ComboResponse }) {
  const update = useUpdateCombo(companyId);
  const optional = (code: ComboStep['code']) => combo.steps.find((s) => s.code === code && s.mode === 'OPTIONAL');
  const policy = (patch: Partial<UpdateComboRequest>): UpdateComboRequest => ({
    enabled: combo.enabled,
    medicalExam: optional('MEDICAL_EXAM')?.active ?? null,
    signatures: optional('SIGNATURES')?.active ?? null,
    trialFirstDays: combo.trialFirstDays,
    trialSecondDays: combo.trialSecondDays,
    ...patch,
  });
  const send = (patch: Partial<UpdateComboRequest>) => update.mutate({ type: combo.employmentType, body: policy(patch) });

  return (
    <div className="space-y-6">
      <Card className="flex flex-wrap items-center justify-between gap-4 p-5">
        <div>
          <h2 className="text-lg font-semibold">{employmentTypeLabel[combo.employmentType]}</h2>
          <p className="mt-1 text-sm text-muted">{combo.enabled ? 'A empresa usa este contrato: ele aparece na nova admissão.' : 'Desligado: não aparece na nova admissão.'}</p>
        </div>
        <Toggle label="Usamos este contrato" checked={combo.enabled} disabled={update.isPending} onChange={(v) => send({ enabled: v })} />
      </Card>

      {update.error && (
        <p className="rounded-field border border-warning/30 bg-warning-soft px-3 py-2 text-sm text-warning" role="alert">
          {update.error.message}
        </p>
      )}

      <section aria-label="Etapas">
        <h3 className="mb-3 text-sm font-medium text-muted">Etapas do caminho</h3>
        <ol className="space-y-2">
          {combo.steps.map((step, i) => (
            <li key={step.code} className={cn('flex flex-wrap items-center gap-3 rounded-field border border-border p-3', !step.active && 'opacity-60')}>
              <span className="flex size-6 items-center justify-center rounded-full border border-border text-xs font-semibold text-muted">{i + 1}</span>
              <div className="min-w-0 flex-1">
                <p className="text-sm font-medium">
                  {stepLabel[step.code]}
                  {step.esocialEvent && <span className="ml-2 text-xs font-normal text-muted">{step.esocialEvent}{step.dueDaysBeforeStart === 1 ? ' · até a véspera do início' : ''}</span>}
                </p>
                {step.legalBasis && <p className="text-xs text-muted">{step.legalBasis}</p>}
              </div>
              {step.mode === 'REQUIRED' ? (
                <Badge>
                  <Lock className="mr-1 size-3" aria-hidden="true" /> Sempre
                </Badge>
              ) : (
                <Toggle
                  label={`${stepLabel[step.code]} nesta empresa`}
                  checked={step.active}
                  disabled={update.isPending || !combo.enabled}
                  onChange={(v) => send(step.code === 'MEDICAL_EXAM' ? { medicalExam: v } : { signatures: v })}
                />
              )}
            </li>
          ))}
        </ol>
      </section>

      {combo.employmentType === 'CLT_TRIAL' && <TrialDays combo={combo} busy={update.isPending} onSave={(first, second) => send({ trialFirstDays: first, trialSecondDays: second })} />}

      <section aria-label="O que a pessoa entrega">
        <h3 className="mb-3 text-sm font-medium text-muted">O que o combo pede</h3>
        <Card className="divide-y divide-border">
          {combo.requirements.map((r) => (
            <div key={r.code} className="flex items-center justify-between gap-3 px-4 py-2.5 text-sm">
              <span>{r.label}</span>
              <span className="shrink-0 text-xs text-muted">
                {stepLabel[r.step]} · {r.required ? 'obrigatório' : 'opcional'}
              </span>
            </div>
          ))}
        </Card>
      </section>
    </div>
  );
}

function TrialDays({ combo, busy, onSave }: { combo: ComboResponse; busy: boolean; onSave: (first: number, second: number) => void }) {
  const [first, setFirst] = useState(String(combo.trialFirstDays ?? 45));
  const [second, setSecond] = useState(String(combo.trialSecondDays ?? 45));
  const total = Number(first) + Number(second);
  const invalid = !Number.isInteger(Number(first)) || Number(first) < 1 || Number(second) < 0 || total > 90;
  return (
    <section aria-label="Experiência">
      <h3 className="mb-3 text-sm font-medium text-muted">Padrão da experiência</h3>
      <Card className="flex flex-wrap items-end gap-4 p-4">
        <Field label="Primeiro período (dias)" className="w-44">
          <Input type="number" min={1} max={90} value={first} onChange={(e) => setFirst(e.target.value)} />
        </Field>
        <Field label="Prorrogação (dias)" className="w-44">
          <Input type="number" min={0} max={89} value={second} onChange={(e) => setSecond(e.target.value)} />
        </Field>
        <Button variant="outline" disabled={busy || invalid} onClick={() => onSave(Number(first), Number(second))}>
          Salvar
        </Button>
        <p className={cn('basis-full text-xs', invalid ? 'text-warning' : 'text-muted')}>
          A lei permite até 90 dias no total, com uma prorrogação (CLT arts. 445 e 451). Total agora: {Number.isFinite(total) ? total : '—'} dias.
        </p>
      </Card>
    </section>
  );
}

function Positions({ companyId }: { companyId: string }) {
  const positions = useJobPositions(companyId);
  const create = useCreateJobPosition(companyId);
  const [name, setName] = useState('');
  const [family, setFamily] = useState('');
  const groups = new Map<string, string[]>();
  (positions.data ?? []).forEach((p) => groups.set(p.family ?? 'Sem família', [...(groups.get(p.family ?? 'Sem família') ?? []), p.name]));

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-lg font-semibold">Cargos</h2>
        <p className="mt-1 text-sm text-muted">A lista que aparece na nova admissão. A família só agrupa; o nível (Júnior, Pleno, Sênior) é escolhido na admissão.</p>
      </div>
      <Card className="p-4">
        <form
          className="flex flex-wrap items-end gap-3"
          onSubmit={(e) => {
            e.preventDefault();
            create.mutate({ name, family: family || null }, { onSuccess: () => setName('') });
          }}
        >
          <Field label="Cargo" className="min-w-56 flex-1">
            <Input value={name} onChange={(e) => setName(e.target.value)} placeholder="Ex.: Dev backend" />
          </Field>
          <Field label="Família" className="w-56">
            <Input value={family} onChange={(e) => setFamily(e.target.value)} placeholder="Ex.: Desenvolvimento" />
          </Field>
          <Button type="submit" disabled={!name.trim() || create.isPending}>
            <Plus className="size-4" /> Adicionar
          </Button>
        </form>
        {create.error && <p className="mt-2 text-sm text-warning">{create.error.message}</p>}
      </Card>
      {[...groups.entries()].map(([fam, names]) => (
        <section key={fam} aria-label={fam}>
          <h3 className="mb-2 text-sm font-medium text-muted">{fam}</h3>
          <Card className="divide-y divide-border">
            {names.map((n) => (
              <p key={n} className="px-4 py-2.5 text-sm">
                {n}
              </p>
            ))}
          </Card>
        </section>
      ))}
    </div>
  );
}

/** Liga/desliga acessível (role="switch"). */
function Toggle({ label, checked, disabled, onChange }: { label: string; checked: boolean; disabled?: boolean; onChange: (v: boolean) => void }) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={label}
      disabled={disabled}
      onClick={() => onChange(!checked)}
      className={cn('relative h-6 w-11 shrink-0 rounded-full transition-colors disabled:opacity-50', checked ? 'bg-brand' : 'bg-border')}
    >
      <span className={cn('absolute top-0.5 size-5 rounded-full bg-white shadow transition-[left]', checked ? 'left-[22px]' : 'left-0.5')} />
    </button>
  );
}

