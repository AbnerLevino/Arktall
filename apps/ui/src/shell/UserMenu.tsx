import { Check, ChevronDown, FlaskConical } from 'lucide-react';
import { MOCKS_ENABLED } from '@/api/mode';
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
import { railHover, railLabel } from './rail';
import { useWorkspace, displayName } from './workspace';

/** `header`: gatilho do cabeçalho global (layout 03 do laboratório) — nome e seta, sem foto (a foto já está na pílula). */
export function UserMenu({ variant = 'rail' }: { variant?: 'rail' | 'header' }) {
  const { me } = useWorkspace();

  // Recarrega a página inteira: nenhuma tela ou consulta da pessoa anterior sobrevive à troca.
  const enterAs = (personId: string) => {
    switchPersona(personId);
    window.location.assign('/');
  };

  return (
    <DropdownMenu>
      {variant === 'header' ? (
        <DropdownMenuTrigger
          aria-label="Sua conta"
          className="flex h-9 min-w-0 items-center gap-1.5 rounded-select px-3 text-item font-medium outline-none hover:bg-menu-hover focus-visible:ring-2 focus-visible:ring-brand"
        >
          <span className="hidden max-w-40 truncate xl:block">{displayName(me.person)}</span>
          <ChevronDown className="size-4 shrink-0 text-muted" />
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
      <DropdownMenuContent side={variant === 'header' ? 'bottom' : 'right'} align="end">
        <DropdownMenuLabel className="text-text">
          <span className="block text-sm font-semibold">{displayName(me.person)}</span>
          <span className="block font-normal text-muted">{me.person.email}</span>
        </DropdownMenuLabel>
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
