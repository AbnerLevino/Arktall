// Seletor de empresa: só aparece para quem tem mais de uma (DEC-RH-35, princípio 6).
// `compact`: uma linha só (marca pequena + nome), para as barras horizontais dos layouts do laboratório.
// `withRole`: na linha compacta, também o papel ("Arktall · Administrador"), para o cabeçalho global do layout 03.

import { Check, ChevronsUpDown } from 'lucide-react';
import { useNavigate } from 'react-router';
import type { MyCompany } from '@/api/types';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { cn } from '@/lib/cn';
import { companyName, hasCompanyChoice, roleLabel, useWorkspace } from './workspace';

function CompanyMark({ company, compact }: { company: MyCompany; compact?: boolean }) {
  return (
    <span
      className={cn(
        'flex shrink-0 items-center justify-center rounded-icon bg-brand font-semibold text-brand-fg',
        compact ? 'size-6 text-xs' : 'size-8 text-sm',
      )}
    >
      {companyName(company)[0]}
    </span>
  );
}

function CompanyLabel({ company, compact, withRole }: { company: MyCompany; compact?: boolean; withRole?: boolean }) {
  if (compact)
    return (
      <span className="truncate text-item font-medium">
        {companyName(company)}
        {withRole && company.role && <span className="font-normal text-muted"> · {roleLabel[company.role]}</span>}
      </span>
    );
  return (
    <span className="min-w-0 text-left">
      <span className="block truncate text-sm font-semibold">{companyName(company)}</span>
      <span className="block truncate text-xs text-muted">{company.role ? roleLabel[company.role] : 'Admissão em andamento'}</span>
    </span>
  );
}

export function CompanySwitcher({ appId, compact, withRole }: { appId: string; compact?: boolean; withRole?: boolean }) {
  const { me, company } = useWorkspace();
  const navigate = useNavigate();
  // Uma empresa só: não há o que escolher, e o nome dela não precisa ocupar espaço na navegação.
  if (!company || !hasCompanyChoice(me)) return null;

  const box = compact ? 'gap-2 px-2 py-1' : 'gap-2.5 px-2 py-1.5';

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        className={cn(
          'flex min-w-0 items-center rounded-menu outline-none hover:bg-menu-hover focus-visible:ring-2 focus-visible:ring-brand',
          compact ? 'rounded-select' : 'w-full',
          box,
        )}
      >
        <CompanyMark company={company} compact={compact} />
        <CompanyLabel company={company} compact={compact} withRole={withRole} />
        <ChevronsUpDown className={cn('shrink-0 text-muted', compact ? 'size-3.5' : 'ml-auto size-4')} />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start" className="w-64">
        <DropdownMenuLabel>Trocar de empresa</DropdownMenuLabel>
        {me.companies.map((c) => (
          <DropdownMenuItem key={c.companyId} onSelect={() => navigate(`/c/${c.companyId}/${appId}`)}>
            <CompanyMark company={c} />
            <CompanyLabel company={c} />
            {c.companyId === company.companyId && <Check className="ml-auto size-4" />}
          </DropdownMenuItem>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
