import { Loader2 } from 'lucide-react';
import { useCompany } from '@/api/queries';
import { PageHeader } from '@/components/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Card } from '@/components/ui/card';
import { useCompanyWorkspace } from '@/shell/workspace';

const formatCnpj = (v: string) =>
  v.length === 14 ? `${v.slice(0, 2)}.${v.slice(2, 5)}.${v.slice(5, 8)}/${v.slice(8, 12)}-${v.slice(12)}` : v;

const statusLabel = { ACTIVE: 'Ativa', SUSPENDED: 'Suspensa', CLOSED: 'Encerrada' } as const;

export function CompanyPage() {
  const { company } = useCompanyWorkspace();
  const { data, isPending } = useCompany(company.companyId);

  return (
    <div>
      <PageHeader
        title="Empresa"
        description="Dados cadastrais. Para alterar, fale com a Arktall: o cadastro é mantido pelo Painel (DEC-RH-40)."
      />
      {isPending || !data ? (
        <Loader2 className="size-5 animate-spin text-muted" />
      ) : (
        <Card className="p-6">
          <dl className="grid gap-x-8 gap-y-5 sm:grid-cols-2">
            <Field label="Razão social" value={data.legalName} />
            <Field label="Nome fantasia" value={data.tradeName ?? '—'} />
            <Field label="CNPJ" value={formatCnpj(data.taxId)} />
            <div>
              <dt className="text-xs text-muted">Situação</dt>
              <dd className="mt-1">
                <Badge tone={data.status === 'ACTIVE' ? 'ok' : 'warning'}>{statusLabel[data.status]}</Badge>
              </dd>
            </div>
          </dl>
          <p className="mt-6 border-t border-border pt-4 text-xs text-muted">
            Endereço, regime tributário, responsável legal e contabilidade entram com o cadastro completo (MVP-1, passo 2).
          </p>
        </Card>
      )}
    </div>
  );
}

function Field({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-xs text-muted">{label}</dt>
      <dd className="mt-1 text-sm font-medium">{value}</dd>
    </div>
  );
}
