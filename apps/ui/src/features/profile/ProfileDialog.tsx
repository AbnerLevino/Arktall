import { useDepartments, useMembers } from '@/api/queries';
import { Avatar } from '@/components/Avatar';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { DialogContent } from '@/components/ui/dialog';
import { companyName, roleLabel, useWorkspace, displayName } from '@/shell/workspace';

const dateFmt = new Intl.DateTimeFormat('pt-BR', { day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC' });

/**
 * Perfil da pessoa logada. Dentro de uma empresa, mostra também o papel e, quando a API entrega, cargo, departamento e
 * início; fora de empresa (Painel, área pessoal), só os dados da pessoa.
 */
export function ProfileDialog() {
  const { me, company, role } = useWorkspace();
  const canSeePeople = role === 'HR' || role === 'ADMIN';
  // Hoje só HR/ADMIN leem a lista da empresa; para os outros, esses dados chegam com o GET /api/me (passo 1b).
  const members = useMembers(company?.companyId ?? '', canSeePeople);
  const departments = useDepartments(company?.companyId ?? '', !!company);
  const mine = members.data?.find((m) => m.membership.personId === me.person.id)?.membership;
  const deptName = mine?.departmentId ? departments.data?.find((d) => d.id === mine.departmentId)?.name : undefined;

  const rows: [string, string | undefined][] = [
    ['E-mail', me.person.email],
    ['Empresa', company ? companyName(company) : undefined],
    ['Cargo', mine?.jobTitle ?? undefined],
    ['Departamento', deptName],
    ['Na empresa desde', mine?.startDate ? dateFmt.format(new Date(`${mine.startDate}T00:00:00Z`)) : undefined],
  ];
  const otherCompanies = me.companies.filter((c) => c.companyId !== company?.companyId);

  return (
    <DialogContent title="Perfil">
      <div className="flex items-center gap-4">
        <Avatar name={displayName(me.person)} size="lg" />
        <div className="min-w-0">
          <p className="truncate text-lg font-semibold">{displayName(me.person)}</p>
          <div className="mt-1 flex flex-wrap gap-1.5">
            {role && <Badge tone="brand">{roleLabel[role]}</Badge>}
            {me.platformAdmin && <Badge>Equipe Arktall</Badge>}
          </div>
        </div>
      </div>

      <dl className="mt-6 divide-y divide-border rounded-field border border-border text-sm">
        {rows
          .filter(([, v]) => v)
          .map(([k, v]) => (
            <div key={k} className="flex justify-between gap-4 px-3 py-2.5">
              <dt className="text-muted">{k}</dt>
              <dd className="truncate text-right font-medium">{v}</dd>
            </div>
          ))}
      </dl>

      {otherCompanies.length > 0 && (
        <p className="mt-4 text-xs text-muted">
          {company ? 'Também participa de' : 'Participa de'}: {otherCompanies.map((c) => companyName(c)).join(', ')}.
        </p>
      )}

      <div className="mt-6 flex justify-end">
        <Button variant="outline" disabled title="Edição do perfil ainda não existe no backend">
          Editar perfil <Badge>em breve</Badge>
        </Button>
      </div>
    </DialogContent>
  );
}
