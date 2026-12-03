import { Check, FlaskConical, LogOut, ShieldCheck, UserRound } from 'lucide-react';
import { useLocation, useNavigate } from 'react-router';
import { MOCKS_ENABLED } from '@/api/mode';
import { endSession } from '@/api/session';
import { Avatar } from '@/components/Avatar';
import { allPersonas, switchPersona } from '@/api/mocks/persona';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { cn } from '@/lib/cn';
import { appPath, platformApps } from './apps';
import { openProfile } from './QuickActions';
import { railHover, railLabel } from './rail';
import { companyName, displayName, hasCompanyChoice, roleLabel, useWorkspace } from './workspace';

/**
 * `header`: gatilho do cabeçalho global (layout 03 do laboratório) — só o avatar. O menu junta o que antes ocupava o
 * cabeçalho: perfil, troca de empresa (só para quem tem mais de uma) e o Painel Arktall (só platform_admin).
 */
export function UserMenu({ variant = 'rail' }: { variant?: 'rail' | 'header' }) {
  const { me, company } = useWorkspace();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const header = variant === 'header';
  // Trocar de empresa mantém o app aberto (Início fora de empresa).
  const currentApp = pathname.startsWith('/c/') ? (pathname.split('/')[3] ?? 'inicio') : 'inicio';
  const painel = platformApps(me)[0];

  // Recarrega a página inteira: nenhuma tela ou consulta da pessoa anterior sobrevive à troca.
  const enterAs = (personId: string) => {
    switchPersona(personId);
    window.location.assign('/');
  };

  return (
    <DropdownMenu>
      {header ? (
        <DropdownMenuTrigger
          aria-label="Sua conta"
          className="flex size-9 items-center justify-center rounded-full outline-none hover:bg-menu-hover focus-visible:ring-2 focus-visible:ring-brand"
        >
          <Avatar name={displayName(me.person)} />
        </DropdownMenuTrigger>
      ) : (
        <DropdownMenuTrigger
          aria-label="Sua conta"
          className={cn('mt-2 flex h-10 items-center gap-3 rounded-select text-left outline-none focus-visible:ring-2 focus-visible:ring-brand', railHover)}
        >
          <span className="flex size-10 shrink-0 items-center justify-center">
            <Avatar name={displayName(me.person)} />
          </span>
          <span className={cn(railLabel, 'min-w-0')}>
            <span className="block truncate text-sm font-medium text-rail-strong">{displayName(me.person)}</span>
            <span className="block truncate text-xs text-rail-fg">{me.person.email}</span>
          </span>
        </DropdownMenuTrigger>
      )}
      <DropdownMenuContent side={header ? 'bottom' : 'right'} align="end" className={header ? 'w-72' : undefined}>
        <DropdownMenuLabel className="text-text">
          <span className="block text-sm font-semibold">{displayName(me.person)}</span>
          <span className="block font-normal text-muted">{me.person.email}</span>
        </DropdownMenuLabel>
        {header && (
          <>
            <DropdownMenuItem onSelect={openProfile}>
              <UserRound className="size-4" /> Ver perfil
            </DropdownMenuItem>
            {painel && (
              <DropdownMenuItem onSelect={() => navigate(appPath(painel, null))}>
                <ShieldCheck className="size-4" /> {painel.label}
              </DropdownMenuItem>
            )}
            {company && hasCompanyChoice(me) && (
              <>
                <DropdownMenuSeparator />
                <DropdownMenuLabel>Empresa</DropdownMenuLabel>
                {me.companies.map((c) => (
                  <DropdownMenuItem key={c.companyId} onSelect={() => navigate(`/c/${c.companyId}/${currentApp}`)}>
                    <span className="w-4">{c.companyId === company.companyId && <Check className="size-4" />}</span>
                    <span>
                      {companyName(c)}
                      <span className="block text-xs text-muted">{c.role ? roleLabel[c.role] : 'Admissão em andamento'}</span>
                    </span>
                  </DropdownMenuItem>
                ))}
              </>
            )}
          </>
        )}
        {!MOCKS_ENABLED && (
          <>
            <DropdownMenuSeparator />
            <DropdownMenuItem
              onSelect={async () => {
                await endSession();
                window.location.assign('/entrar');
              }}
            >
              <LogOut className="size-4" /> Sair
            </DropdownMenuItem>
          </>
        )}
        {MOCKS_ENABLED && (
          <>
            <DropdownMenuSeparator />
            <DropdownMenuLabel className="flex items-center gap-1.5">
              <FlaskConical className="size-3.5" /> Modo simulado: entrar como
            </DropdownMenuLabel>
            {allPersonas().map((p) => (
              <DropdownMenuItem key={p.personId} onSelect={() => enterAs(p.personId)}>
                <span className="w-4">{p.personId === me.person.id && <Check className="size-4" />}</span>
                <span>
                  {p.name}
                  <span className="block text-xs text-muted">{p.hint}</span>
                </span>
              </DropdownMenuItem>
            ))}
          </>
        )}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
