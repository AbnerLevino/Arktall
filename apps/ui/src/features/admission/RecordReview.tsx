import { Eye, Loader2, ShieldAlert } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { apiGet } from '@/api/client';
import { Button } from '@/components/ui/button';
import { useAdmissionRecord } from './api';
import { DocumentLink } from './components';
import { ReviewSplit } from './DocumentReview';
import { BANKS, formatCep, formatCpf, formatPhone, formatPis } from './format';
import type { RowProps } from './ItemActions';
import { dateBR, dateTimeBR } from './labels';
import { currentDocument, isValidCpf, itemsIn } from './logic';
import type { AdmissionItem, RecordView } from './types';

// Card Ficha do candidato do RH (DEC-RH-74): o RH seleciona o formulário e vê os dados que a pessoa preencheu, com
// verificações automáticas, antes de aprovar. A ficha vem mascarada (CPF, conta, PIS); "Mostrar completo" faz a leitura
// auditada (GET …/record/sensitive — VIEW_SENSITIVE na auditoria) e vale para a tela inteira até sair dela. Raça/cor e
// deficiência só existem na leitura completa.

const MARITAL: Record<string, string> = {
  SINGLE: 'Solteiro(a)',
  MARRIED: 'Casado(a)',
  STABLE_UNION: 'União estável',
  DIVORCED: 'Divorciado(a)',
  SEPARATED: 'Separado(a)',
  WIDOWED: 'Viúvo(a)',
};
const EDUCATION: Record<string, string> = {
  ELEMENTARY: 'Fundamental',
  HIGH_SCHOOL_INCOMPLETE: 'Médio incompleto',
  HIGH_SCHOOL: 'Médio completo',
  HIGHER_INCOMPLETE: 'Superior incompleto',
  HIGHER: 'Superior completo',
  POSTGRADUATE: 'Pós-graduação',
  MASTER: 'Mestrado',
  DOCTORATE: 'Doutorado',
};
const RACE: Record<string, string> = {
  WHITE: 'Branca',
  BLACK: 'Preta',
  BROWN: 'Parda',
  YELLOW: 'Amarela',
  INDIGENOUS: 'Indígena',
  NOT_INFORMED: 'Prefere não informar',
};
const DISABILITY: Record<string, string> = {
  PHYSICAL: 'Física',
  HEARING: 'Auditiva',
  VISUAL: 'Visual',
  INTELLECTUAL: 'Intelectual',
  MENTAL: 'Mental',
  REHABILITATED: 'Reabilitado(a)',
};
const RELATIONSHIP: Record<string, string> = {
  CHILD: 'Filho(a)',
  STEPCHILD: 'Enteado(a)',
  SPOUSE: 'Cônjuge',
  PARTNER: 'Companheiro(a)',
  PARENT: 'Pai/mãe',
  OTHER: 'Outro',
};
const ACCOUNT: Record<string, string> = { CHECKING: 'Corrente', SAVINGS: 'Poupança', SALARY: 'Salário', PAYMENT: 'Pagamento' };

/** Idade em anos completos numa data civil (AAAA-MM-DD). */
function age(birth: string, today = new Date()) {
  const [y, m, d] = birth.split('-').map(Number);
  let years = today.getFullYear() - y;
  if (today.getMonth() + 1 < m || (today.getMonth() + 1 === m && today.getDate() < d)) years -= 1;
  return years;
}

type Row = [label: string, value: ReactNode];
type Check = { ok: boolean; text: string };

export function RecordReview({ row }: { row: RowProps }) {
  const { a, companyId } = row;
  const masked = useAdmissionRecord(companyId, a.id, a.inviteAccepted);
  const [full, setFull] = useState<RecordView | null>(null);
  const [loadingFull, setLoadingFull] = useState(false);
  const [fullError, setFullError] = useState<string | null>(null);
  const record = full ?? masked.data;

  const showFull = async () => {
    setLoadingFull(true);
    setFullError(null);
    try {
      setFull(await apiGet<RecordView>(`/api/companies/${companyId}/admissions/${a.id}/record/sensitive`));
    } catch (e) {
      setFullError((e as Error).message);
    } finally {
      setLoadingFull(false);
    }
  };

  return (
    <ReviewSplit
      row={row}
      testId="record-review"
      height="@3xl:h-[34rem]"
      blocks={[{ title: 'Formulários e ciências', items: itemsIn(a, 'RECORD', 'JOB') }]}
      ready={(i) => i.status !== 'PENDING'}
      body={(item) =>
        masked.isPending ? (
          <p className="flex items-center gap-2 py-6 text-sm text-muted">
            <Loader2 className="size-4 animate-spin" /> Abrindo a ficha…
          </p>
        ) : (
          <ItemData item={item} record={record} full={full !== null} firstDayNotes={a.firstDayNotes} companyId={companyId} onShowFull={showFull} loadingFull={loadingFull} />
        )
      }
      footer={(item) =>
        item.kind === 'FORM_SECTION' && (
          <>
            {full ? (
              <span className="flex items-center gap-1.5 text-xs text-muted">
                <ShieldAlert className="size-3.5" /> Dados completos: esta leitura ficou registrada na auditoria.
              </span>
            ) : (
              <Button size="sm" variant="ghost" className="-ml-2" onClick={showFull} disabled={loadingFull}>
                {loadingFull ? <Loader2 className="size-3.5 animate-spin" /> : <Eye className="size-3.5" />} Mostrar completo
              </Button>
            )}
            {fullError && <span className="text-xs text-warning">{fullError}</span>}
          </>
        )
      }
    />
  );
}

function ItemData({
  item,
  record,
  full,
  firstDayNotes,
  companyId,
  onShowFull,
  loadingFull,
}: {
  item: AdmissionItem;
  record: RecordView | undefined;
  full: boolean;
  firstDayNotes: string | null;
  companyId: string;
  onShowFull: () => void;
  loadingFull: boolean;
}) {
  if (item.kind === 'ACKNOWLEDGEMENT') {
    const doc = currentDocument(item);
    return (
      <div className="space-y-3 text-sm">
        {item.code === 'FIRST_DAY' && firstDayNotes && <p className="rounded-field border border-border bg-surface p-3">{firstDayNotes}</p>}
        {doc && (
          <p className="flex flex-wrap items-center gap-2">
            <span className="text-muted">Texto confirmado:</span> <DocumentLink companyId={companyId} doc={doc} />
          </p>
        )}
        <p className={item.acknowledgedAt ? 'text-ok' : 'text-muted'}>
          {item.acknowledgedAt ? `Ciência registrada em ${dateTimeBR(item.acknowledgedAt)}.` : 'A pessoa ainda não deu ciência.'}
        </p>
      </div>
    );
  }

  if (item.status === 'PENDING' || !record) return <Empty>A pessoa ainda não preencheu este formulário.</Empty>;
  const p = record.personal ?? {};

  switch (item.formCode) {
    case 'PERSONAL_DATA': {
      if (!record.personal) return <Empty>A pessoa ainda não preencheu este formulário.</Empty>;
      const cpf = p.cpf ?? '';
      const checks: Check[] = [];
      if (full && cpf) checks.push(isValidCpf(cpf) ? { ok: true, text: 'CPF válido' } : { ok: false, text: 'CPF inválido' });
      if (p.birthDate) {
        const years = age(p.birthDate);
        checks.push(years >= 14 ? { ok: true, text: `${years} anos` } : { ok: false, text: `${years} anos: abaixo da idade mínima para trabalhar` });
      }
      if (p.postalCode) checks.push(p.postalCode.replace(/\D/g, '').length === 8 ? { ok: true, text: 'CEP completo' } : { ok: false, text: 'CEP incompleto' });
      const rows: Row[] = [
        ['Nome completo', p.fullName],
        ['Nome social', p.socialName],
        ['Nascimento', p.birthDate && `${dateBR(p.birthDate)} (${age(p.birthDate)} anos)`],
        ['CPF', full ? formatCpf(cpf) : cpf],
        ['Estado civil', p.maritalStatus && MARITAL[p.maritalStatus]],
        ['Escolaridade', p.educationLevel && EDUCATION[p.educationLevel]],
        ['Nacionalidade', p.nationality],
        ['Naturalidade', p.birthplace],
        ['Nome da mãe', p.motherName],
        ['PIS/NIS', p.pisNis && (full ? formatPis(p.pisNis) : p.pisNis)],
        ['Endereço', [p.street, p.number, p.complement].filter(Boolean).join(', ') + (p.district ? ` — ${p.district}` : '')],
        ['Cidade', p.city && `${p.city}/${p.state}`],
        ['CEP', p.postalCode && formatCep(p.postalCode)],
        ['Celular', p.phone && formatPhone(p.phone)],
        ['E-mail pessoal', p.personalEmail],
        ['Emergência', [p.emergencyContactName, p.emergencyContactPhone && formatPhone(p.emergencyContactPhone)].filter(Boolean).join(' · ')],
      ];
      return <Data rows={rows} checks={checks} hint={full ? undefined : 'CPF e PIS mascarados: "Mostrar completo" para conferir com o documento.'} />;
    }
    case 'SENSITIVE_DATA':
      if (!full)
        return (
          <div className="rounded-field border border-border p-4 text-sm">
            <p className="flex items-center gap-2 font-medium">
              <ShieldAlert className="size-4 text-warning" /> Dados sensíveis (LGPD art. 5º, II)
            </p>
            <p className="mt-1 text-muted">Raça/cor e deficiência só aparecem na leitura completa, que fica registrada na auditoria.</p>
            <Button size="sm" variant="outline" className="mt-3" onClick={onShowFull} disabled={loadingFull}>
              {loadingFull ? <Loader2 className="size-3.5 animate-spin" /> : <Eye className="size-3.5" />} Ver dados sensíveis
            </Button>
          </div>
        );
      return (
        <Data
          rows={[
            ['Raça/cor', record.sensitive?.raceColor && RACE[record.sensitive.raceColor]],
            ['Pessoa com deficiência', record.sensitive?.hasDisability == null ? null : record.sensitive.hasDisability ? 'Sim' : 'Não'],
            ['Tipo de deficiência', record.sensitive?.disabilityType && DISABILITY[record.sensitive.disabilityType]],
          ]}
        />
      );
    case 'BENEFITS':
      return <Data rows={[['Vale-transporte', record.transportVoucherOptIn == null ? null : record.transportVoucherOptIn ? 'Quer receber' : 'Não precisa']]} />;
    case 'DEPENDENTS':
      if (record.noDependents) return <Data rows={[['Dependentes', 'Declarou que não tem dependentes']]} />;
      if (record.dependents.length === 0) return <Empty>Nenhum dependente informado.</Empty>;
      return (
        <ul className="divide-y divide-border rounded-field border border-border text-sm">
          {record.dependents.map((d, i) => (
            <li key={i} className="px-4 py-3">
              <p className="font-medium">
                {d.fullName} <span className="font-normal text-muted">· {RELATIONSHIP[d.relationship] ?? d.relationship}</span>
              </p>
              <p className="text-xs text-muted">
                Nascimento {dateBR(d.birthDate)} ({age(d.birthDate)} anos) · CPF {d.cpf ? (full ? formatCpf(d.cpf) : d.cpf) : '—'} ·{' '}
                {[d.forIncomeTax && 'imposto de renda', d.forFamilyAllowance && 'salário-família'].filter(Boolean).join(' e ') || 'sem uso em IR ou salário-família'}
              </p>
            </li>
          ))}
        </ul>
      );
    case 'BANK_ACCOUNT': {
      const b = record.bankAccount;
      if (!b) return <Empty>A pessoa ainda não preencheu este formulário.</Empty>;
      const bank = BANKS.find((x) => x.code === b.bankCode)?.name;
      return (
        <Data
          rows={[
            ['Banco', bank ? `${b.bankCode} · ${bank}` : b.bankCode],
            ['Agência', b.branch],
            ['Conta', b.accountNumber],
            ['Tipo', ACCOUNT[b.accountType] ?? b.accountType],
            ['Chave Pix', b.pixKey],
          ]}
          hint={full ? undefined : 'Conta e Pix mascarados: "Mostrar completo" para conferir.'}
        />
      );
    }
    default:
      return <Empty>Sem dados para mostrar neste item.</Empty>;
  }
}

function Data({ rows, checks = [], hint }: { rows: Row[]; checks?: Check[]; hint?: string }) {
  const shown = rows.filter(([, v]) => v != null && v !== '');
  return (
    <div className="@container">
      {checks.length > 0 && (
        <p className="mb-3 flex flex-wrap gap-1.5">
          {checks.map((c) => (
            <span key={c.text} className={c.ok ? 'rounded-item bg-ok-soft px-2 py-0.5 text-xs text-ok' : 'rounded-item bg-warning-soft px-2 py-0.5 text-xs text-warning'}>
              {c.ok ? '✓' : '!'} {c.text}
            </span>
          ))}
        </p>
      )}
      <dl className="grid gap-x-6 gap-y-2.5 text-sm @lg:grid-cols-[9rem_1fr]">
        {shown.map(([k, v]) => (
          <div key={k} className="contents">
            <dt className="text-muted">{k}</dt>
            <dd className="min-w-0 break-words">{v}</dd>
          </div>
        ))}
      </dl>
      {hint && <p className="mt-3 text-xs text-muted">{hint}</p>}
    </div>
  );
}

function Empty({ children }: { children: ReactNode }) {
  return <p className="rounded-field border border-dashed border-border p-6 text-center text-sm text-muted">{children}</p>;
}
