import { Loader2, Plus, Trash2 } from 'lucide-react';
import { useEffect, useState, type ReactNode } from 'react';
import { Button } from '@/components/ui/button';
import { Choice, Field, Input, Select } from '@/components/ui/field';
import { BANKS, digits, formatCep, formatCpf, formatPhone, formatPis, rules, UFS } from '../format';
import type { FormCode, RecordView } from '../types';

// Formulários da ficha, um por FormCode (mesmos campos e regras de RecordForms.java). Obrigatórios com "*", máscara
// ao digitar, erro embaixo do campo (depois de sair dele ou ao tentar salvar). Rascunho salvo automaticamente no
// aparelho ("salvamento automático por seção", §5.2); o servidor confere tudo de novo.

type Values = Record<string, unknown>;
type Errors = Record<string, string | null>;

const str = (v: unknown) => (v == null ? '' : String(v));

function useForm(key: string, initial: Values, validate: (v: Values) => Errors) {
  const storageKey = `arktall.draft.${key}`;
  const [values, setValues] = useState<Values>(() => {
    try {
      const saved = localStorage.getItem(storageKey);
      return saved ? { ...initial, ...(JSON.parse(saved) as Values) } : initial;
    } catch {
      return initial;
    }
  });
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [submitted, setSubmitted] = useState(false);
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

  const all = validate(values);
  const errorOf = (k: string) => (submitted || touched[k] ? (all[k] ?? null) : null);
  return {
    values,
    set: (k: string, v: unknown) => setValues((x) => ({ ...x, [k]: v })),
    touch: (k: string) => setTouched((t) => ({ ...t, [k]: true })),
    errorOf,
    invalid: Object.values(all).some(Boolean),
    errorCount: Object.values(all).filter(Boolean).length,
    submitted,
    markSubmitted: () => setSubmitted(true),
    savedAt,
    clear: () => {
      try {
        localStorage.removeItem(storageKey);
      } catch {
        // idem
      }
    },
  };
}

type Form = ReturnType<typeof useForm>;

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

/** Moldura comum: grade de duas colunas no computador, legenda do "*", rascunho, erros e o botão Salvar. */
function Shell({ children, f, p, onValid }: { children: ReactNode; f: Form; p: FormProps; onValid: () => void }) {
  const { saved } = p;
  const { clear } = f;
  useEffect(() => {
    if (saved) clear();
  }, [saved, clear]);
  return (
    <form
      noValidate
      className="grid gap-4"
      onSubmit={(e) => {
        e.preventDefault();
        f.markSubmitted();
        if (!f.invalid) onValid();
      }}
    >
      <fieldset disabled={p.disabled} className="grid gap-x-4 gap-y-4 disabled:opacity-70 md:grid-cols-2">
        {children}
      </fieldset>
      {p.error && (
        <p className="text-sm text-warning" role="alert">
          {p.error}
        </p>
      )}
      {f.submitted && f.invalid && (
        <p className="text-sm text-warning" role="alert">
          {f.errorCount === 1 ? 'Confira o campo destacado.' : `Confira os ${f.errorCount} campos destacados.`}
        </p>
      )}
      {!p.disabled && (
        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border pt-3">
          <span className="text-xs text-muted">
            <span className="text-brand-light">*</span> obrigatório{f.savedAt ? ' · rascunho salvo neste aparelho' : ''}
          </span>
          <Button type="submit" disabled={p.busy}>
            {p.busy && <Loader2 className="size-4 animate-spin" />} Salvar
          </Button>
        </div>
      )}
    </form>
  );
}

/** Campo de texto ligado ao formulário, com máscara opcional. `wide` ocupa as duas colunas. */
function TextField({
  f,
  name,
  label,
  required,
  hint,
  wide,
  format,
  ...props
}: {
  f: Form;
  name: string;
  label: string;
  required?: boolean;
  hint?: string;
  wide?: boolean;
  format?: (v: string) => string;
} & React.InputHTMLAttributes<HTMLInputElement>) {
  const error = f.errorOf(name);
  return (
    <Field label={label} required={required} hint={hint} error={error} className={wide ? 'md:col-span-2' : undefined}>
      <Input
        name={name}
        value={str(f.values[name])}
        onChange={(e) => f.set(name, format ? format(e.target.value) : e.target.value)}
        onBlur={() => f.touch(name)}
        aria-invalid={!!error}
        aria-required={required}
        {...props}
      />
    </Field>
  );
}

function SelectField({ f, name, label, required, hint, wide, children }: { f: Form; name: string; label: string; required?: boolean; hint?: string; wide?: boolean; children: ReactNode }) {
  const error = f.errorOf(name);
  return (
    <Field label={label} required={required} hint={hint} error={error} className={wide ? 'md:col-span-2' : undefined}>
      <Select
        name={name}
        value={str(f.values[name])}
        onChange={(e) => f.set(name, e.target.value || null)}
        onBlur={() => f.touch(name)}
        aria-invalid={!!error}
        aria-required={required}
      >
        {children}
      </Select>
    </Field>
  );
}

function SectionTitle({ children }: { children: ReactNode }) {
  return <p className="-mb-1 pt-2 text-xs font-semibold uppercase tracking-wider text-muted md:col-span-2">{children}</p>;
}

// ---------- Seus dados ----------

function validatePersonal(v: Values): Errors {
  const s = (k: string) => str(v[k]);
  return {
    fullName: rules.required(s('fullName')) ?? (s('fullName').trim().split(/\s+/).length < 2 ? 'Nome e sobrenome' : null),
    birthDate: rules.pastDate(s('birthDate')),
    cpf: rules.cpf(s('cpf')),
    pisNis: rules.pis(s('pisNis')),
    postalCode: rules.cep(s('postalCode')),
    street: rules.required(s('street')),
    number: rules.required(s('number')),
    district: rules.required(s('district')),
    city: rules.required(s('city')),
    state: rules.required(s('state')),
    phone: rules.phone(s('phone')),
    personalEmail: rules.email(s('personalEmail')),
    emergencyContactPhone: rules.phone(s('emergencyContactPhone'), false),
  };
}

function PersonalForm(p: FormProps) {
  const r = p.record?.personal ?? {};
  const f = useForm(
    p.itemId,
    {
      ...r,
      cpf: formatCpf(str(r.cpf)),
      postalCode: formatCep(str(r.postalCode)),
      phone: formatPhone(str(r.phone)),
      pisNis: formatPis(str(r.pisNis)),
      emergencyContactPhone: formatPhone(str(r.emergencyContactPhone)),
    },
    validatePersonal,
  );
  return (
    <Shell
      f={f}
      p={p}
      onValid={() =>
        p.onSave({
          ...f.values,
          pisNis: digits(str(f.values.pisNis)) || null,
          postalCode: formatCep(str(f.values.postalCode)),
        })
      }
    >
      <SectionTitle>Identificação</SectionTitle>
      <TextField f={f} name="fullName" label="Nome completo" required wide autoComplete="name" />
      <TextField f={f} name="socialName" label="Nome social" hint="Como você prefere ser chamada(o) no dia a dia." wide />
      <TextField f={f} name="birthDate" label="Data de nascimento" required type="date" autoComplete="bday" />
      <TextField f={f} name="cpf" label="CPF" required inputMode="numeric" placeholder="000.000.000-00" format={formatCpf} />
      <SelectField f={f} name="maritalStatus" label="Estado civil">
        <option value="">Selecione</option>
        <option value="SINGLE">Solteiro(a)</option>
        <option value="MARRIED">Casado(a)</option>
        <option value="STABLE_UNION">União estável</option>
        <option value="DIVORCED">Divorciado(a)</option>
        <option value="SEPARATED">Separado(a)</option>
        <option value="WIDOWED">Viúvo(a)</option>
      </SelectField>
      <SelectField f={f} name="educationLevel" label="Escolaridade">
        <option value="">Selecione</option>
        <option value="ELEMENTARY">Fundamental</option>
        <option value="HIGH_SCHOOL_INCOMPLETE">Médio incompleto</option>
        <option value="HIGH_SCHOOL">Médio completo</option>
        <option value="HIGHER_INCOMPLETE">Superior incompleto</option>
        <option value="HIGHER">Superior completo</option>
        <option value="POSTGRADUATE">Pós-graduação</option>
        <option value="MASTER">Mestrado</option>
        <option value="DOCTORATE">Doutorado</option>
      </SelectField>
      <TextField f={f} name="nationality" label="Nacionalidade" placeholder="Brasileira" />
      <TextField f={f} name="birthplace" label="Naturalidade" placeholder="Cidade/UF onde nasceu" />
      <TextField f={f} name="motherName" label="Nome da mãe" hint="Pedido pelo eSocial." />
      <TextField f={f} name="pisNis" label="PIS/NIS" hint="Se já trabalhou com carteira assinada." inputMode="numeric" placeholder="000.00000.00-0" format={formatPis} />

      <SectionTitle>Endereço</SectionTitle>
      <TextField f={f} name="postalCode" label="CEP" required inputMode="numeric" placeholder="00000-000" autoComplete="postal-code" format={formatCep} />
      <TextField f={f} name="street" label="Rua" required autoComplete="address-line1" />
      <TextField f={f} name="number" label="Número" required />
      <TextField f={f} name="complement" label="Complemento" placeholder="Apto, bloco…" />
      <TextField f={f} name="district" label="Bairro" required />
      <TextField f={f} name="city" label="Cidade" required autoComplete="address-level2" />
      <SelectField f={f} name="state" label="Estado (UF)" required>
        <option value="">Selecione</option>
        {UFS.map((uf) => (
          <option key={uf} value={uf}>
            {uf}
          </option>
        ))}
      </SelectField>

      <SectionTitle>Contato</SectionTitle>
      <TextField f={f} name="phone" label="Celular" required inputMode="tel" placeholder="(00) 00000-0000" autoComplete="tel" format={formatPhone} />
      <TextField f={f} name="personalEmail" label="E-mail pessoal" type="email" autoComplete="email" />
      <TextField f={f} name="emergencyContactName" label="Contato de emergência" placeholder="Nome" />
      <TextField f={f} name="emergencyContactPhone" label="Telefone do contato" inputMode="tel" placeholder="(00) 00000-0000" format={formatPhone} />
    </Shell>
  );
}

// ---------- eSocial (sensíveis) ----------

function SensitiveForm(p: FormProps) {
  const s = p.record?.sensitive;
  const f = useForm(
    p.itemId,
    { raceColor: s?.raceColor ?? null, hasDisability: s?.hasDisability ?? null, disabilityType: s?.disabilityType ?? null },
    (v) => ({
      raceColor: rules.required(str(v.raceColor)),
      hasDisability: v.hasDisability == null ? 'Obrigatório' : null,
      disabilityType: v.hasDisability === true ? rules.required(str(v.disabilityType)) : null,
    }),
  );
  return (
    <Shell f={f} p={p} onValid={() => p.onSave({ ...f.values, disabilityType: f.values.hasDisability ? f.values.disabilityType : null })}>
      <SelectField f={f} name="raceColor" label="Raça/cor (autodeclarada, padrão do IBGE)" required wide>
        <option value="">Selecione</option>
        <option value="WHITE">Branca</option>
        <option value="BLACK">Preta</option>
        <option value="BROWN">Parda</option>
        <option value="YELLOW">Amarela</option>
        <option value="INDIGENOUS">Indígena</option>
        <option value="NOT_INFORMED">Prefiro não informar</option>
      </SelectField>
      <Field as="div" label="Você é pessoa com deficiência?" required error={f.errorOf('hasDisability')}>
        <Choice
          name="Pessoa com deficiência"
          value={f.values.hasDisability == null ? null : f.values.hasDisability ? 'yes' : 'no'}
          onChange={(x) => f.set('hasDisability', x === 'yes')}
          options={[
            { value: 'no', label: 'Não' },
            { value: 'yes', label: 'Sim' },
          ]}
        />
      </Field>
      {f.values.hasDisability === true && (
        <SelectField f={f} name="disabilityType" label="Tipo de deficiência" required>
          <option value="">Selecione</option>
          <option value="PHYSICAL">Física</option>
          <option value="HEARING">Auditiva</option>
          <option value="VISUAL">Visual</option>
          <option value="INTELLECTUAL">Intelectual</option>
          <option value="MENTAL">Mental</option>
          <option value="REHABILITATED">Reabilitado(a)</option>
        </SelectField>
      )}
    </Shell>
  );
}

// ---------- Dados bancários ----------

function BankForm(p: FormProps) {
  const b = p.record?.bankAccount;
  const known = BANKS.some((x) => x.code === b?.bankCode);
  const f = useForm(
    p.itemId,
    {
      bankChoice: b?.bankCode ? (known ? b.bankCode : 'OTHER') : '',
      bankCode: b?.bankCode ?? '',
      branch: b?.branch ?? '',
      accountNumber: b?.accountNumber ?? '',
      accountType: b?.accountType ?? 'CHECKING',
      pixKey: b?.pixKey ?? '',
    },
    (v) => ({
      bankChoice: rules.required(str(v.bankChoice)),
      bankCode: v.bankChoice === 'OTHER' ? rules.bankCode(str(v.bankCode)) : null,
      branch: rules.required(str(v.branch)) ?? (digits(str(v.branch)).length < 3 ? 'Agência incompleta' : null),
      accountNumber: rules.required(str(v.accountNumber)) ?? (/\d/.test(str(v.accountNumber)) ? null : 'Conta inválida'),
      accountType: rules.required(str(v.accountType)),
    }),
  );
  const code = f.values.bankChoice === 'OTHER' ? digits(str(f.values.bankCode)) : str(f.values.bankChoice);
  return (
    <Shell
      f={f}
      p={p}
      onValid={() =>
        p.onSave({
          bankCode: code,
          branch: str(f.values.branch).trim(),
          accountNumber: str(f.values.accountNumber).trim(),
          accountType: f.values.accountType,
          pixKey: str(f.values.pixKey).trim() || null,
        })
      }
    >
      <SelectField f={f} name="bankChoice" label="Banco" required>
        <option value="">Selecione</option>
        {BANKS.map((x) => (
          <option key={x.code} value={x.code}>
            {x.code} · {x.name}
          </option>
        ))}
        <option value="OTHER">Outro banco</option>
      </SelectField>
      {f.values.bankChoice === 'OTHER' ? (
        <TextField f={f} name="bankCode" label="Código do banco" required inputMode="numeric" maxLength={3} placeholder="000" format={(x) => digits(x).slice(0, 3)} />
      ) : (
        <div className="hidden md:block" />
      )}
      <TextField f={f} name="branch" label="Agência" required inputMode="numeric" placeholder="0000" format={(x) => x.replace(/[^\d-]/g, '').slice(0, 10)} />
      <TextField f={f} name="accountNumber" label="Conta com dígito" required placeholder="00000-0" format={(x) => x.replace(/[^\dXx-]/g, '').slice(0, 20)} />
      <Field as="div" label="Tipo de conta" required error={f.errorOf('accountType')} className="md:col-span-2">
        <Choice
          name="Tipo de conta"
          value={str(f.values.accountType) || null}
          onChange={(x) => f.set('accountType', x)}
          options={[
            { value: 'CHECKING', label: 'Corrente' },
            { value: 'SAVINGS', label: 'Poupança' },
            { value: 'SALARY', label: 'Salário' },
            { value: 'PAYMENT', label: 'Pagamento' },
          ]}
        />
      </Field>
      <TextField f={f} name="pixKey" label="Chave Pix" hint="CPF, e-mail, celular ou chave aleatória." wide />
    </Shell>
  );
}

// ---------- Dependentes ----------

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
  const f = useForm(
    p.itemId,
    {
      noDependents: rec?.noDependents ?? false,
      dependents: (rec?.dependents ?? []).map((x) => ({ ...x, cpf: formatCpf(x.cpf ?? '') })),
    },
    (v) => {
      const deps = (v.dependents as Dep[]) ?? [];
      const errors: Errors = {
        list: !v.noDependents && deps.length === 0 ? 'Adicione um dependente ou marque que não tem.' : null,
      };
      if (!v.noDependents) {
        deps.forEach((d, i) => {
          errors[`${i}.fullName`] = rules.required(d.fullName);
          errors[`${i}.birthDate`] = rules.pastDate(d.birthDate);
          errors[`${i}.cpf`] = rules.cpf(d.cpf, d.forIncomeTax);
        });
      }
      return errors;
    },
  );
  const deps = (f.values.dependents as Dep[]) ?? [];
  const noDeps = Boolean(f.values.noDependents);
  const setDep = (i: number, patch: Partial<Dep>) => f.set('dependents', deps.map((x, j) => (j === i ? { ...x, ...patch } : x)));
  return (
    <Shell f={f} p={p} onValid={() => p.onSave({ noDependents: noDeps, dependents: noDeps ? [] : deps.map((x) => ({ ...x, cpf: digits(x.cpf) || null })) })}>
      <label className="flex items-center gap-2 text-sm md:col-span-2">
        <input type="checkbox" checked={noDeps} onChange={(e) => f.set('noDependents', e.target.checked)} name="noDependents" />
        Não tenho dependentes
      </label>
      {!noDeps &&
        deps.map((dep, i) => (
          <div key={i} className="grid gap-x-4 gap-y-3 rounded-field border border-border p-3 md:col-span-2 md:grid-cols-2">
            <div className="flex items-center justify-between md:col-span-2">
              <span className="text-xs font-medium text-muted">Dependente {i + 1}</span>
              <button type="button" aria-label="Remover dependente" className="text-muted hover:text-warning" onClick={() => f.set('dependents', deps.filter((_, j) => j !== i))}>
                <Trash2 className="size-4" />
              </button>
            </div>
            <Field label="Nome completo" required error={f.errorOf(`${i}.fullName`)} className="md:col-span-2">
              <Input value={dep.fullName} onChange={(e) => setDep(i, { fullName: e.target.value })} onBlur={() => f.touch(`${i}.fullName`)} aria-invalid={!!f.errorOf(`${i}.fullName`)} />
            </Field>
            <Field label="Nascimento" required error={f.errorOf(`${i}.birthDate`)}>
              <Input type="date" value={dep.birthDate} onChange={(e) => setDep(i, { birthDate: e.target.value })} onBlur={() => f.touch(`${i}.birthDate`)} aria-invalid={!!f.errorOf(`${i}.birthDate`)} />
            </Field>
            <Field label="Parentesco" required>
              <Select value={dep.relationship} onChange={(e) => setDep(i, { relationship: e.target.value })}>
                <option value="CHILD">Filho(a)</option>
                <option value="STEPCHILD">Enteado(a)</option>
                <option value="SPOUSE">Cônjuge</option>
                <option value="PARTNER">Companheiro(a)</option>
                <option value="PARENT">Pai/mãe</option>
                <option value="OTHER">Outro</option>
              </Select>
            </Field>
            <Field label="CPF" required={dep.forIncomeTax} hint={dep.forIncomeTax ? 'O imposto de renda exige o CPF.' : undefined} error={f.errorOf(`${i}.cpf`)}>
              <Input inputMode="numeric" placeholder="000.000.000-00" value={dep.cpf} onChange={(e) => setDep(i, { cpf: formatCpf(e.target.value) })} onBlur={() => f.touch(`${i}.cpf`)} aria-invalid={!!f.errorOf(`${i}.cpf`)} />
            </Field>
            <div className="flex flex-col justify-end gap-2 pb-1 text-sm">
              <label className="flex items-center gap-2">
                <input type="checkbox" checked={dep.forIncomeTax} onChange={(e) => setDep(i, { forIncomeTax: e.target.checked })} />
                Dependente no imposto de renda
              </label>
              <label className="flex items-center gap-2">
                <input type="checkbox" checked={dep.forFamilyAllowance} onChange={(e) => setDep(i, { forFamilyAllowance: e.target.checked })} />
                Salário-família
              </label>
            </div>
          </div>
        ))}
      {!noDeps && (
        <div className="md:col-span-2">
          <Button
            type="button"
            variant="outline"
            onClick={() => f.set('dependents', [...deps, { fullName: '', birthDate: '', cpf: '', relationship: 'CHILD', forIncomeTax: false, forFamilyAllowance: false }])}
          >
            <Plus className="size-4" /> Adicionar dependente
          </Button>
          {f.errorOf('list') && <p className="mt-1 text-xs text-warning">{f.errorOf('list')}</p>}
        </div>
      )}
    </Shell>
  );
}

// ---------- Vale-transporte ----------

function BenefitsForm(p: FormProps) {
  const f = useForm(p.itemId, { transportVoucherOptIn: p.record?.transportVoucherOptIn ?? null }, (v) => ({
    transportVoucherOptIn: v.transportVoucherOptIn == null ? 'Escolha uma opção' : null,
  }));
  const v = f.values.transportVoucherOptIn;
  return (
    <Shell f={f} p={p} onValid={() => p.onSave({ transportVoucherOptIn: v })}>
      <Field as="div" label="Você quer vale-transporte?" required error={f.errorOf('transportVoucherOptIn')} className="md:col-span-2">
        <Choice
          name="Vale-transporte"
          value={v == null ? null : v ? 'yes' : 'no'}
          onChange={(x) => f.set('transportVoucherOptIn', x === 'yes')}
          options={[
            { value: 'yes', label: 'Quero vale-transporte' },
            { value: 'no', label: 'Não preciso' },
          ]}
        />
      </Field>
    </Shell>
  );
}
