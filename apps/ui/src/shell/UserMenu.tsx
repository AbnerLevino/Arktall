import { Check, FlaskConical } from 'lucide-react';
import { MOCKS_ENABLED } from '@/api/mode';
import { Avatar } from '@/components/Avatar';
import { personas } from '@/api/mocks/data';
import { switchPersona } from '@/api/mocks/persona';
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

export function UserMenu() {
  const { me } = useWorkspace();

  // Recarrega a página inteira: nenhuma tela ou consulta da pessoa anterior sobrevive à troca.
  const enterAs = (personId: string) => {
    switchPersona(personId);
    window.location.assign('/');
  };

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        aria-label="Sua conta"
        className={cn('mt-2 flex h-11 items-center gap-3 rounded-menu text-left outline-none focus-visible:ring-2 focus-visible:ring-white/40', railHover)}
      >
        <span className="flex size-11 shrink-0 items-center justify-center">
          <Avatar name={displayName(me.person)} />
        </span>
        <span className={cn(railLabel, 'min-w-0')}>
          <span className="block truncate text-sm font-medium text-white">{displayName(me.person)}</span>
          <span className="block truncate text-xs text-rail-fg">{me.person.email}</span>
        </span>
      </DropdownMenuTrigger>
      <DropdownMenuContent side="right" align="end">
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
            {personas.map((p) => (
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
