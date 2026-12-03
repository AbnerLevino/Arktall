import { Loader2, UserPlus, Users } from 'lucide-react';
import { useDepartments, useMembers } from '@/api/queries';
import { EmptyState } from '@/components/EmptyState';
import { PageHeader } from '@/components/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { ExportButton } from '@/features/export/ExportButton';
import { roleLabel, useCompanyWorkspace } from '@/shell/workspace';

export function PeoplePage() {
  const { company } = useCompanyWorkspace();
  const members = useMembers(company.companyId, true);
  const departments = useDepartments(company.companyId);
  const deptName = new Map(departments.data?.map((d) => [d.id, d.name]));
  const active = members.data?.filter((m) => m.membership.endDate === null) ?? [];

  return (
    <div>
      <PageHeader
        title="Pessoas"
        description="Quem trabalha na empresa, em que área e com qual papel no Arktall."
        actions={
          <div className="flex items-center gap-2">
            <ExportButton />
            <Button disabled title="Chega com o convite de equipe (MVP-1, passo 3)">
              <UserPlus className="size-4" /> Convidar pessoa
            </Button>
          </div>
        }
      />
      {members.isPending ? (
        <Loader2 className="size-5 animate-spin text-muted" />
      ) : active.length === 0 ? (
        <EmptyState icon={Users} title="Ninguém na equipe ainda">
          Convide as pessoas da empresa para que elas entrem no Arktall. Cada convite gera um código para a pessoa digitar.
        </EmptyState>
      ) : (
        <Card className="overflow-hidden">
          <table className="w-full text-sm">
            <thead className="border-b border-border bg-bg text-left text-xs text-muted">
              <tr>
                <th className="px-4 py-2.5 font-medium">Pessoa</th>
                <th className="px-4 py-2.5 font-medium">Cargo</th>
                <th className="px-4 py-2.5 font-medium">Departamento</th>
                <th className="px-4 py-2.5 font-medium">Papel</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {active.map((m) => (
                <tr key={m.membership.id}>
                  <td className="px-4 py-3">
                    <span className="block font-medium">{m.name}</span>
                    <span className="block text-xs text-muted">{m.email}</span>
                  </td>
                  <td className="px-4 py-3 text-muted">{m.membership.jobTitle ?? '—'}</td>
                  <td className="px-4 py-3">
                    {m.membership.departmentId ? (
                      deptName.get(m.membership.departmentId)
                    ) : (
                      <Badge tone="warning">sem departamento</Badge>
                    )}
                  </td>
                  <td className="px-4 py-3">
                    <Badge tone={m.membership.role === 'MEMBER' ? 'neutral' : 'brand'}>{m.membership.role ? roleLabel[m.membership.role] : 'Em admissão'}</Badge>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}
    </div>
  );
}
