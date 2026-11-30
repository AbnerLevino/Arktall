import { Loader2, Plus, Trash2 } from 'lucide-react';
import { useEffect, useState, type ReactNode } from 'react';
import { Button } from '@/components/ui/button';
import { Choice, Field, Input, Select } from '@/components/ui/field';
import { isValidCpf } from '../logic';
import type { FormCode, RecordView } from '../types';

// Formulários da ficha, um por FormCode (mesmos campos de RecordForms.java). Rascunho salvo automaticamente no
// aparelho a cada mudança ("salvamento automático por seção", §5.2); o envio ao RH valida tudo no servidor.

type Values = Record<string, unknown>;

function useDraft(key: string, initial: Values) {
  const storageKey = `arktall.draft.${key}`;
  const [values, setValues] = useState<Values>(() => {
    try {
      const saved = localStorage.getItem(storageKey);
      return saved ? { ...initial, ...(JSON.parse(saved) as Values) } : initial;
    } catch {
      return initial;
    }
  });
  const [savedAt, setSavedAt] = useState<Date | null>(null);
  useEffect(() => {
    const t = setTimeout(() => {
      try {
        localStorage.setItem(storageKey, JSON.stringify(values));
        setSavedAt(new Date());
      } catch {
        // sem armazenamento: o rascunho vale só nesta tela
      }
    }, 600);
    return () => clearTimeout(t);
  }, [storageKey, values]);
  const clear = () => {
    try {
      localStorage.removeItem(storageKey);
    } catch {
      // idem
    }
  };
  return { values, set: (k: string, v: unknown) => setValues((x) => ({ ...x, [k]: v })), setAll: setValues, savedAt, clear };
}

const str = (v: unknown) => (v == null ? '' : String(v));

export interface FormProps {
  itemId: string;
  formCode: FormCode;
  record: RecordView | undefined;
  disabled: boolean;
  busy: boolean;
  error: string | null;
  onSave: (body: Values) => void;
  /** Avisado quando o envio deu certo (para limpar o rascunho). */
  saved: boolean;
}

export function RecordForm(props: FormProps) {
  switch (props.formCode) {
    case 'PERSONAL_DATA':
      return <PersonalForm {...props} />;
    case 'SENSITIVE_DATA':
      return <SensitiveForm {...props} />;
    case 'BANK_ACCOUNT':
      return <BankForm {...props} />;
    case 'DEPENDENTS':
      return <DependentsForm {...props} />;
    case 'BENEFITS':
      return <BenefitsForm {...props} />;
  }
}

function Shell({ children, draft, p, onSubmit, localError }: { children: ReactNode; draft: { savedAt: Date | null; clear: () => void }; p: FormProps; onSubmit: () => void; localError?: string | null }) {
  useEffect(() => {
    if (p.saved) draft.clear();
  }, [p.saved, draft]);
  return (
    <form
      className="grid gap-4"
      onSubmit={(e) => {
        e.preventDefault();
        onSubmit();
      }}
    >
      <fieldset disabled={p.disabled} className="grid gap-4 disabled:opacity-70">
        {children}
      </fieldset>
      {(localError || p.error) && (
        <p className="text-sm text-warning" role="alert">
          {localError ?? p.error}
        </p>
      )}
      {!p.disabled && (
        <div className="flex items-center justify-between gap-3">
          <span className="text-xs text-muted">{draft.savedAt ? 'Rascunho salvo neste aparelho' : ''}</span>
          <Button type="submit" disabled={p.busy || !!localError}>
            {p.busy && <Loader2 className="size-4 animate-spin" />} Salvar
          </Button>
        </div>
      )}
    </form>
  );
}

function PersonalForm(p: FormProps) {
  const r = p.record?.personal ?? {};
  const d = useDraft(p.itemId, { ...r });
  const v = d.values;
  const cpf = str(v.cpf);
  const cpfError = cpf.replace(/\D/g, '').length === 11 && !isValidCpf(cpf) ? 'CPF inválido: confira os números.' : null;
  const input = (k: string, label: string, props: Record<string, unknown> = {}, hint?: string) => (
    <Field label={label} hint={hint}>
      <Input value={str(v[k])} onChange={(e) => d.set(k, e.target.value)} name={k} {...props} />
    </Field>
  );
  return (
    <Shell draft={d} p={p} localError={cpfError} onSubmit={() => p.onSave(v)}>
      {input('fullName', 'Nome completo', { autoComplete: 'name' })}
      {input('socialName', 'Nome social (opcional)', {}, 'Como você prefere ser chamada(o) no dia a dia.')}
      <div className="grid gap-4 sm:grid-cols-2">
        {input('birthDate', 'Data de nascimento', { type: 'date', autoComplete: 'bday' })}
        {input('cpf', 'CPF', { inputMode: 'numeric', placeholder: '000.000.000-00' })}
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Estado civil">
          <Select value={str(v.maritalStatus)} onChange={(e) => d.set('maritalStatus', e.target.value || null)} name="maritalStatus">
            <option value="">Selecione</option>
            <option value="SINGLE">Solteiro(a)</option>
            <option value="MARRIED">Casado(a)</option>
            <option value="STABLE_UNION">União estável</option>
            <option value="DIVORCED">Divorciado(a)</option>
            <option value="SEPARATED">Separado(a)</option>
            <option value="WIDOWED">Viúvo(a)</option>
          </Select>
        </Field>
        <Field label="Escolaridade">
          <Select value={str(v.educationLevel)} onChange={(e) => d.set('educationLevel', e.target.value || null)} name="educationLevel">
            <option value="">Selecione</option>
            <option value="HIGH_SCHOOL">Ensino médio</option>
            <option value="HIGHER_INCOMPLETE">Superior incompleto</option>
            <option value="HIGHER">Superior completo</option>
            <option value="POSTGRADUATE">Pós-graduação</option>
            <option value="MASTER">Mestrado</option>
            <option value="DOCTORATE">Doutorado</option>
          </Select>
        </Field>
      </div>
      {input('motherName', 'Nome da mãe', {}, 'Pedido pelo eSocial.')}
      {input('pisNis', 'PIS/NIS (se tiver)', { inputMode: 'numeric' })}
      <div className="grid gap-4 sm:grid-cols-[10rem_1fr]">
        {input('postalCode', 'CEP', { inputMode: 'numeric', autoComplete: 'postal-code' })}
        {input('street', 'Rua', { autoComplete: 'address-line1' })}
      </div>
      <div className="grid gap-4 sm:grid-cols-[8rem_1fr]">
        {input('number', 'Número')}
        {input('complement', 'Complemento (opcional)')}
      </div>
      <div className="grid gap-4 sm:grid-cols-[1fr_1fr_5rem]">
        {input('district', 'Bairro')}
        {input('city', 'Cidade', { autoComplete: 'address-level2' })}
        {input('state', 'UF', { maxLength: 2, autoComplete: 'address-level1' })}
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        {input('phone', 'Celular', { inputMode: 'tel', autoComplete: 'tel' })}
        {input('personalEmail', 'E-mail pessoal (opcional)', { type: 'email', autoComplete: 'email' })}
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        {input('emergencyContactName', 'Contato de emergência (opcional)')}
        {input('emergencyContactPhone', 'Telefone do contato', { inputMode: 'tel' })}
      </div>
    </Shell>
  );
}

function SensitiveForm(p: FormProps) {
  const s = p.record?.sensitive;
  const d = useDraft(p.itemId, { raceColor: s?.raceColor ?? null, hasDisability: s?.hasDisability ?? null, disabilityType: s?.disabilityType ?? null });
  const v = d.values;
  return (
    <Shell draft={d} p={p} onSubmit={() => p.onSave(v)}>
      <Field label="Raça/cor (autodeclarada, padrão do IBGE)">
        <Select value={str(v.raceColor)} onChange={(e) => d.set('raceColor', e.target.value || null)} name="raceColor">
          <option value="">Selecione</option>
          <option value="WHITE">Branca</option>
          <option value="BLACK">Preta</option>
          <option value="BROWN">Parda</option>
          <option value="YELLOW">Amarela</option>
          <option value="INDIGENOUS">Indígena</option>
          <option value="NOT_INFORMED">Prefiro não informar</option>
        </Select>
      </Field>
      <div>
        <p className="mb-1.5 text-xs font-medium text-muted">Você é pessoa com deficiência?</p>
        <Choice
          name="Pessoa com deficiência"
          value={v.hasDisability == null ? null : v.hasDisability ? 'yes' : 'no'}
          onChange={(x) => d.set('hasDisability', x === 'yes')}
          options={[
            { value: 'no', label: 'Não' },
            { value: 'yes', label: 'Sim' },
          ]}
        />
      </div>
      {v.hasDisability === true && (
        <Field label="Tipo de deficiência">
          <Select value={str(v.disabilityType)} onChange={(e) => d.set('disabilityType', e.target.value || null)} name="disabilityType">
            <option value="">Selecione</option>
            <option value="PHYSICAL">Física</option>
            <option value="HEARING">Auditiva</option>
            <option value="VISUAL">Visual</option>
            <option value="INTELLECTUAL">Intelectual</option>
            <option value="MENTAL">Mental</option>
            <option value="REHABILITATED">Reabilitado(a)</option>
          </Select>
        </Field>
      )}
    </Shell>
  );
}

function BankForm(p: FormProps) {
  const b = p.record?.bankAccount;
  const d = useDraft(p.itemId, { bankCode: b?.bankCode ?? '', branch: b?.branch ?? '', accountNumber: b?.accountNumber ?? '', accountType: b?.accountType ?? 'CHECKING', pixKey: b?.pixKey ?? '' });
  const v = d.values;
  return (
    <Shell draft={d} p={p} onSubmit={() => p.onSave(v)}>
      <div className="grid gap-4 sm:grid-cols-[8rem_8rem_1fr]">
        <Field label="Banco (código)" hint="Ex.: 341, 260">
          <Input inputMode="numeric" maxLength={3} value={str(v.bankCode)} onChange={(e) => d.set('bankCode', e.target.value)} name="bankCode" />
        </Field>
        <Field label="Agência">
          <Input inputMode="numeric" value={str(v.branch)} onChange={(e) => d.set('branch', e.target.value)} name="branch" />
        </Field>
        <Field label="Conta com dígito">
          <Input value={str(v.accountNumber)} onChange={(e) => d.set('accountNumber', e.target.value)} name="accountNumber" />
        </Field>
      </div>
      <Choice
        name="Tipo de conta"
        value={str(v.accountType) || null}
        onChange={(x) => d.set('accountType', x)}
        options={[
          { value: 'CHECKING', label: 'Corrente' },
          { value: 'SAVINGS', label: 'Poupança' },
          { value: 'SALARY', label: 'Salário' },
          { value: 'PAYMENT', label: 'Pagamento' },
        ]}
      />
      <Field label="Chave Pix (opcional)">
        <Input value={str(v.pixKey)} onChange={(e) => d.set('pixKey', e.target.value)} name="pixKey" />
      </Field>
    </Shell>
  );
}

interface Dep {
  fullName: string;
  birthDate: string;
  cpf: string;
  relationship: string;
  forIncomeTax: boolean;
  forFamilyAllowance: boolean;
}

function DependentsForm(p: FormProps) {
  const rec = p.record;
  const d = useDraft(p.itemId, {
    noDependents: rec?.noDependents ?? false,
    dependents: (rec?.dependents ?? []).map((x) => ({ ...x, cpf: x.cpf ?? '' })),
  });
  const deps = (d.values.dependents as Dep[]) ?? [];
  const setDeps = (next: Dep[]) => d.set('dependents', next);
  const noDeps = Boolean(d.values.noDependents);
  return (
    <Shell
      draft={d}
      p={p}
      onSubmit={() => p.onSave({ noDependents: noDeps, dependents: noDeps ? [] : deps.map((x) => ({ ...x, cpf: x.cpf || null })) })}
    >
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={noDeps} onChange={(e) => d.set('noDependents', e.target.checked)} name="noDependents" />
        Não tenho dependentes
      </label>
      {!noDeps && (
        <div className="grid gap-3">
          {deps.map((dep, i) => (
            <div key={i} className="grid gap-3 rounded-field border border-border p-3">
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-muted">Dependente {i + 1}</span>
                <button type="button" aria-label="Remover dependente" className="text-muted hover:text-warning" onClick={() => setDeps(deps.filter((_, j) => j !== i))}>
                  <Trash2 className="size-4" />
                </button>
              </div>
              <Field label="Nome completo">
                <Input value={dep.fullName} onChange={(e) => setDeps(deps.map((x, j) => (j === i ? { ...x, fullName: e.target.value } : x)))} />
              </Field>
              <div className="grid gap-3 sm:grid-cols-3">
                <Field label="Nascimento">
                  <Input type="date" value={dep.birthDate} onChange={(e) => setDeps(deps.map((x, j) => (j === i ? { ...x, birthDate: e.target.value } : x)))} />
                </Field>
                <Field label="Parentesco">
                  <Select value={dep.relationship} onChange={(e) => setDeps(deps.map((x, j) => (j === i ? { ...x, relationship: e.target.value } : x)))}>
                    <option value="CHILD">Filho(a)</option>
                    <option value="STEPCHILD">Enteado(a)</option>
                    <option value="SPOUSE">Cônjuge</option>
                    <option value="PARTNER">Companheiro(a)</option>
                    <option value="PARENT">Pai/mãe</option>
                    <option value="OTHER">Outro</option>
                  </Select>
                </Field>
                <Field label={dep.forIncomeTax ? 'CPF' : 'CPF (opcional)'}>
                  <Input inputMode="numeric" value={dep.cpf} onChange={(e) => setDeps(deps.map((x, j) => (j === i ? { ...x, cpf: e.target.value } : x)))} />
                </Field>
              </div>
              <div className="flex flex-wrap gap-4 text-sm">
                <label className="flex items-center gap-2">
                  <input type="checkbox" checked={dep.forIncomeTax} onChange={(e) => setDeps(deps.map((x, j) => (j === i ? { ...x, forIncomeTax: e.target.checked } : x)))} />
                  Dependente no IR
                </label>
                <label className="flex items-center gap-2">
                  <input type="checkbox" checked={dep.forFamilyAllowance} onChange={(e) => setDeps(deps.map((x, j) => (j === i ? { ...x, forFamilyAllowance: e.target.checked } : x)))} />
                  Salário-família
                </label>
              </div>
            </div>
          ))}
          <Button
            type="button"
            variant="outline"
            onClick={() => setDeps([...deps, { fullName: '', birthDate: '', cpf: '', relationship: 'CHILD', forIncomeTax: false, forFamilyAllowance: false }])}
          >
            <Plus className="size-4" /> Adicionar dependente
          </Button>
        </div>
      )}
    </Shell>
  );
}

function BenefitsForm(p: FormProps) {
  const d = useDraft(p.itemId, { transportVoucherOptIn: p.record?.transportVoucherOptIn ?? null });
  const v = d.values.transportVoucherOptIn;
  return (
    <Shell draft={d} p={p} onSubmit={() => p.onSave({ transportVoucherOptIn: v })}>
      <Choice
        name="Vale-transporte"
        value={v == null ? null : v ? 'yes' : 'no'}
        onChange={(x) => d.set('transportVoucherOptIn', x === 'yes')}
        options={[
          { value: 'yes', label: 'Quero vale-transporte' },
          { value: 'no', label: 'Não preciso' },
        ]}
      />
    </Shell>
  );
}
