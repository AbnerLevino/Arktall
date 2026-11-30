import { CalendarClock, ChevronRight, Loader2, UserPlus } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router';
import { useDepartments } from '@/api/queries';
import { EmptyState } from '@/components/EmptyState';
import { PageHeader } from '@/components/PageHeader';
import { Card } from '@/components/ui/card';
import { cn } from '@/lib/cn';
import { useCompanyWorkspace } from '@/shell/workspace';
import { useAdmissions } from './api';
import { ProgressBar, StatusBadge } from './components';
import { employmentTypeLabel, statusLabel, whenLabel } from './labels';
import type { AdmissionStatus } from './types';

const FILTERS: { value: AdmissionStatus | null; label: string }[] = [
  { value: null, label: 'Todas' },
  { value: 'AWAITING_ADMITTEE', label: statusLabel.AWAITING_ADMITTEE },
  { value: 'IN_REVIEW', label: statusLabel.IN_REVIEW },
  { value: 'RETURNED', label: statusLabel.RETURNED },
  { value: 'WITH_ACCOUNTANT', label: statusLabel.WITH_ACCOUNTANT },
  { value: 'CONCLUDED', label: statusLabel.CONCLUDED },
];

/** RH › Admissões: lista com estado e progresso (ADMISSAO-TECNICO §5.1). */
export function AdmissionsPage() {
  const { company } = useCompanyWorkspace();
  const [filter, setFilter] = useState<AdmissionStatus | null>(null);
  const admissions = useAdmissions(company.companyId, filter ?? undefined);
  const departments = useDepartments(company.companyId);
  const deptName = new Map(departments.data?.map((d) => [d.id, d.name]));
  const newPath = `/c/${company.companyId}/rh/admissoes/nova`;

  return (
    <div>
      <PageHeader
        title="Admissões"
        description="Quem está entrando na empresa e o que falta para cada pessoa começar."
        actions={
          <Link
            to={newPath}
            className="inline-flex h-9 items-center gap-2 rounded-button bg-brand px-4 text-sm font-medium text-brand-fg hover:opacity-90"
          >
            <UserPlus className="size-4" /> Nova admissão
          </Link>
        }
      />

      <div className="mb-5 flex flex-wrap gap-1.5" role="tablist" aria-label="Filtrar por estado">
        {FILTERS.map((f) => (
          <button
            key={f.label}
            role="tab"
            aria-selected={filter === f.value}
            onClick={() => setFilter(f.value)}
            className={cn(
              'h-8 rounded-full border px-3 text-xs font-medium transition-colors',
              filter === f.value
                ? 'border-brand bg-brand-soft text-brand-light'
                : 'border-border text-muted hover:border-border-active hover:text-text',
            )}
          >
            {f.label}
          </button>
        ))}
      </div>

      {admissions.isPending ? (
        <Loader2 className="size-5 animate-spin text-muted" />
      ) : admissions.isError ? (
        <p className="text-sm text-muted">Não foi possível carregar as admissões: {admissions.error.message}</p>
      ) : admissions.data.length === 0 ? (
        <EmptyState icon={UserPlus} title={filter ? 'Nenhuma admissão neste estado' : 'Nenhuma admissão ainda'}>
          Comece pela pessoa escolhida: você define o contrato, o Arktall monta a lista do que ela precisa enviar e gera
          um link para ela preencher pelo celular.
        </EmptyState>
      ) : (
        <Card className="divide-y divide-border overflow-hidden">
          {admissions.data.map((a) => (
            <Link key={a.id} to={`/c/${company.companyId}/rh/admissoes/${a.id}`} className="group block px-5 py-4 hover:bg-elevated/60">
              <div className="flex items-center justify-between gap-3">
                <p className="truncate font-medium">{a.inviteeName}</p>
                <div className="flex shrink-0 items-center gap-2">
                  <StatusBadge status={a.status} />
                  <ChevronRight className="size-4 text-muted transition-transform group-hover:translate-x-0.5" />
                </div>
              </div>
              <div className="mt-1.5 flex flex-wrap items-center justify-between gap-x-6 gap-y-2">
                <p className="min-w-0 truncate text-xs text-muted">
                  {a.jobTitle ?? 'Sem cargo'} · {employmentTypeLabel[a.employmentType]}
                  {a.departmentId && deptName.get(a.departmentId) ? ` · ${deptName.get(a.departmentId)}` : ''}
                </p>
                <div className="flex items-center gap-5">
                  <span className={cn('flex items-center gap-1.5 whitespace-nowrap text-xs', a.startsSoonWithPending ? 'text-warning' : 'text-muted')}>
                    {a.startsSoonWithPending && <CalendarClock className="size-3.5" />}
                    começa {whenLabel(a.startDate)}
                  </span>
                  <span className="flex w-32 items-center gap-2" title={`${a.progress.awaitingReview} esperando revisão`}>
                    <ProgressBar
                      done={a.progress.resolved}
                      total={a.progress.total}
                      tone={a.status === 'CONCLUDED' ? 'ok' : a.progress.returned > 0 ? 'warning' : 'brand'}
                    />
                    <span className="whitespace-nowrap text-xs text-muted">
                      {a.progress.resolved}/{a.progress.total}
                    </span>
                  </span>
                </div>
              </div>
            </Link>
          ))}
        </Card>
      )}
    </div>
  );
}
