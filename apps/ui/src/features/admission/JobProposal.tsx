import { Briefcase, Building2, Wallet } from 'lucide-react';
import type { ReactNode } from 'react';
import { Card } from '@/components/ui/card';
import { cn } from '@/lib/cn';
import { roleLabel } from '@/shell/workspace';
import { dateBR, employmentTypeLabel, money } from './labels';
import type { AdmissionDetail } from './types';

// Card "Vaga" (DEC-RH-74): card de informação, compacto e da altura do conteúdo — proposta (cargo, salário, onde) em
// destaque e os detalhes (datas, papel, contato, primeiro dia) numa faixa curta embaixo. Usado no detalhe do RH e na tela
// do admitido. O conteúdo se reorganiza pela largura do próprio card (container queries). Campos que a admissão ainda não
// guarda ("o que vai fazer", benefícios) não aparecem: entram quando a rodada decidir esses campos.

/** Card de um assunto, com título; `@container` deixa o conteúdo reagir à largura do card, não à da tela. */
export function Band({ title, className, children }: { title: string; className?: string; children: ReactNode }) {
  return (
    <Card className={cn('@container min-w-0 p-6', className)}>
      <p className="mb-4 text-xs font-semibold uppercase tracking-wider text-brand-light">{title}</p>
      {children}
    </Card>
  );
}

export function JobCard({ a, departmentName, managerName, className }: { a: AdmissionDetail; departmentName?: string | null; managerName?: string | null; className?: string }) {
  const contractor = a.employmentType === 'CONTRACTOR';
  const pay = contractor ? a.contractValue : a.salaryAmount;
  const endLabel = a.employmentType === 'CLT_TRIAL' ? 'Fim da experiência' : 'Fim do contrato';
  const facts: [string, string][] = [
    ['Início', dateBR(a.startDate)],
    [endLabel, a.endDate ? dateBR(a.endDate) : 'sem data de fim'],
    ['Papel no Arktall', roleLabel[a.role]],
  ];
  if (a.inviteeEmail) facts.push(['E-mail', a.inviteeEmail]);
  return (
    <Band title="Vaga" className={className}>
      <div className="grid gap-5 @md:grid-cols-2 @2xl:grid-cols-3">
        <Highlight icon={<Briefcase className="size-4" />} value={a.jobTitle ?? 'Sem cargo definido'} sub={employmentTypeLabel[a.employmentType]} />
        <Highlight
          icon={<Wallet className="size-4" />}
          value={pay === null ? '—' : `${money(pay)} /mês`}
          sub={[contractor ? 'valor do contrato' : 'salário bruto', a.weeklyHours ? `${a.weeklyHours} h por semana` : null].filter(Boolean).join(' · ')}
        />
        <Highlight
          icon={<Building2 className="size-4" />}
          value={departmentName ?? 'Departamento a definir'}
          sub={managerName ? `Gestor(a): ${managerName}` : 'Gestor(a) a definir'}
        />
      </div>
      <div className="mt-5 border-t border-border pt-4 text-sm">
        <p className="flex flex-wrap gap-x-6 gap-y-1.5">
          {facts.map(([k, v]) => (
            <span key={k} className="min-w-0">
              <span className="text-muted">{k}</span> {v}
            </span>
          ))}
        </p>
        {a.firstDayNotes && (
          <p className="mt-1.5">
            <span className="text-muted">Primeiro dia</span> {a.firstDayNotes}
          </p>
        )}
      </div>
    </Band>
  );
}

function Highlight({ icon, value, sub }: { icon: ReactNode; value: string; sub: string }) {
  return (
    <div className="flex min-w-0 gap-3">
      <span className="mt-1 text-muted">{icon}</span>
      <div className="min-w-0">
        <p className="truncate text-lg font-semibold tracking-tight">{value}</p>
        <p className="text-sm text-muted">{sub}</p>
      </div>
    </div>
  );
}
