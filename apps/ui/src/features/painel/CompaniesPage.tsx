import { Building2, Loader2, Plus, Search } from 'lucide-react';
import { useState } from 'react';
import { useCompanySearch } from '@/api/queries';
import { EmptyState } from '@/components/EmptyState';
import { PageHeader } from '@/components/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';

export function CompaniesPage() {
  const [q, setQ] = useState('');
  const { data, isPending } = useCompanySearch(q.trim(), true);

  return (
    <div>
      <PageHeader
        title="Empresas"
        description="Empresas clientes do Arktall. O cadastro e o código de ativação saem daqui."
        actions={
          <Button disabled title="Cadastro completo chega no MVP-1, passo 2">
            <Plus className="size-4" /> Nova empresa
          </Button>
        }
      />
      <label className="mb-4 flex items-center gap-2 rounded-field border border-border bg-surface px-3 focus-within:border-border-active focus-within:ring-2 focus-within:ring-brand/30">
        <Search className="size-4 text-muted" />
        <input
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder="Buscar por nome ou CNPJ"
          className="h-10 w-full bg-transparent text-sm outline-none placeholder:text-muted"
        />
      </label>
      {isPending ? (
        <Loader2 className="size-5 animate-spin text-muted" />
      ) : !data?.length ? (
        <EmptyState icon={Building2} title="Nenhuma empresa encontrada">
          Confira o nome ou o CNPJ. Empresa nova entra pelo botão "Nova empresa".
        </EmptyState>
      ) : (
        <Card className="divide-y divide-border">
          {data.map((c) => (
            <div key={c.id} className="flex items-center gap-3 px-4 py-3">
              <Building2 className="size-4 text-muted" />
              <div className="min-w-0">
                <span className="block truncate font-medium">{c.tradeName ?? c.legalName}</span>
                <span className="block truncate text-xs text-muted">{c.legalName}</span>
              </div>
              <Badge tone={c.status === 'ACTIVE' ? 'ok' : 'warning'} className="ml-auto">
                {c.status === 'ACTIVE' ? 'Ativa' : c.status === 'SUSPENDED' ? 'Suspensa' : 'Encerrada'}
              </Badge>
            </div>
          ))}
        </Card>
      )}
    </div>
  );
}
