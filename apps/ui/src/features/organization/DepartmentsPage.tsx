import { FolderTree, Loader2, Plus } from 'lucide-react';
import { useDepartmentManagers, useDepartments, useMembers } from '@/api/queries';
import type { DepartmentResponse } from '@/api/types';
import { EmptyState } from '@/components/EmptyState';
import { PageHeader } from '@/components/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { ExportButton } from '@/features/export/ExportButton';
import { useCompanyWorkspace } from '@/shell/workspace';

export function DepartmentsPage() {
  const { company, role } = useCompanyWorkspace();
  const canManage = role === 'HR' || role === 'ADMIN';
  const departments = useDepartments(company.companyId);
  const managers = useDepartmentManagers(company.companyId);
  const members = useMembers(company.companyId, canManage);

  const memberName = new Map(members.data?.map((m) => [m.membership.id, m.name]));
  const managerOf = new Map(managers.data?.map((m) => [m.departmentId, m.membershipId]));
  const list = departments.data ?? [];
  const children = (parent: string | null) => list.filter((d) => d.parentDepartmentId === parent);

  const renderTree = (parent: string | null, depth: number) =>
    children(parent).map((d: DepartmentResponse) => {
      const managerId = managerOf.get(d.id);
      return (
        <li key={d.id}>
          <div className="flex items-center gap-3 px-4 py-3" style={{ paddingLeft: `${1 + depth * 1.5}rem` }}>
            <FolderTree className="size-4 shrink-0 text-muted" />
            <span className="font-medium">{d.name}</span>
            <span className="ml-auto text-sm">
              {managerId ? (
                <span className="text-muted">{memberName.get(managerId) ?? 'Com gestor'}</span>
              ) : (
                <Badge tone="warning">sem gestor</Badge>
              )}
            </span>
          </div>
          {children(d.id).length > 0 && (
            <ul className="divide-y divide-border border-t border-border">{renderTree(d.id, depth + 1)}</ul>
          )}
        </li>
      );
    });

  return (
    <div>
      <PageHeader
        title="Departamentos"
        description="Como a empresa se organiza e quem responde por cada área."
        actions={
          <div className="flex items-center gap-2">
            <ExportButton />
            {canManage && (
              <Button disabled title="Criação pela tela chega no MVP-1, passo 6">
                <Plus className="size-4" /> Novo departamento
              </Button>
            )}
          </div>
        }
      />
      {departments.isPending ? (
        <Loader2 className="size-5 animate-spin text-muted" />
      ) : list.length === 0 ? (
        <EmptyState icon={FolderTree} title="Nenhum departamento ainda">
          Departamentos dizem onde cada pessoa trabalha e quem é o gestor dela. Comece pelos grandes (Desenvolvimento,
          Comercial, Suporte) e detalhe depois.
        </EmptyState>
      ) : (
        <Card className="overflow-hidden">
          <ul className="divide-y divide-border">{renderTree(null, 0)}</ul>
        </Card>
      )}
    </div>
  );
}
