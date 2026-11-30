// Seletor de empresa: só vira menu para quem tem mais de uma (DEC-RH-35, princípio 6).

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
import { companyName, roleLabel, useWorkspace } from './workspace';

function CompanyMark({ company }: { company: MyCompany }) {
  return (
    <span className="flex size-8 shrink-0 items-center justify-center rounded-icon bg-brand text-sm font-semibold text-brand-fg">
      {companyName(company)[0]}
    </span>
  );
}

function CompanyLabel({ company }: { company: MyCompany }) {
  return (
    <span className="min-w-0 text-left">
      <span className="block truncate text-sm font-semibold">{companyName(company)}</span>
      <span className="block truncate text-xs text-muted">{company.role ? roleLabel[company.role] : 'Admissão em andamento'}</span>
    </span>
  );
}

export function CompanySwitcher({ appId }: { appId: string }) {
  const { me, company } = useWorkspace();
  const navigate = useNavigate();
  if (!company) return null;

  if (me.companies.length < 2) {
    return (
      <div className="flex items-center gap-2.5 px-2 py-1.5">
        <CompanyMark company={company} />
        <CompanyLabel company={company} />
      </div>
    );
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger className="flex w-full items-center gap-2.5 rounded-menu px-2 py-1.5 outline-none hover:bg-select-hover focus-visible:ring-2 focus-visible:ring-brand">
        <CompanyMark company={company} />
        <CompanyLabel company={company} />
        <ChevronsUpDown className="ml-auto size-4 shrink-0 text-muted" />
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
