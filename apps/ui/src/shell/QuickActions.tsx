import { Download, Settings } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Avatar } from '@/components/Avatar';
import { Dialog, DialogTrigger } from '@/components/ui/dialog';
import { ExportDialog } from '@/features/export/ExportDialog';
import { ProfileDialog } from '@/features/profile/ProfileDialog';
import { SettingsDialog } from '@/features/settings/SettingsDialog';
import { cn } from '@/lib/cn';
import { useWorkspace, displayName } from './workspace';

const iconButton =
  'flex items-center justify-center rounded-full text-muted outline-none transition-colors hover:bg-select-hover hover:text-text focus-visible:ring-2 focus-visible:ring-brand';

const timeFmt = new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit' });
const dateFmt = new Intl.DateTimeFormat('pt-BR', { weekday: 'short', day: 'numeric', month: 'short' });

/** "ter., 1 de dez." → "Ter., 1 de dez." (o `capitalize` do CSS subia todas as palavras: "1 De Dez."). */
function capitalizeFirst(s: string) {
  return s.charAt(0).toUpperCase() + s.slice(1);
}

/** Hora atual, atualizada na virada de cada minuto (não a cada segundo: a pílula não mostra segundos). */
function useNow() {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    let timer: ReturnType<typeof setTimeout>;
    const tick = () => {
      const d = new Date();
      setNow(d);
      timer = setTimeout(tick, 60_000 - (d.getSeconds() * 1000 + d.getMilliseconds()));
    };
    timer = setTimeout(tick, 60_000 - (now.getSeconds() * 1000 + now.getMilliseconds()));
    return () => clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps -- agenda só uma vez; o tick se reagenda sozinho
  }, []);
  return now;
}

/**
 * Pílula da casca, no canto superior direito de toda tela logada: hora e data, exportar, configurações e perfil.
 * Cada botão abre um modal, que só monta enquanto aberto (cada abertura começa do zero e não consulta a API à toa).
 * Exportar só aparece dentro de uma empresa: fora dela (Painel, área pessoal) não há dados de empresa para exportar.
 */
export function QuickActions({ className }: { className?: string }) {
  const { me, company } = useWorkspace();
  const now = useNow();
  const [open, setOpen] = useState<'export' | 'settings' | 'profile' | null>(null);
  const bind = (id: NonNullable<typeof open>) => ({
    open: open === id,
    onOpenChange: (v: boolean) => setOpen(v ? id : null),
  });

  return (
    <div
      className={cn('flex h-10 items-center gap-0.5 rounded-full border border-border bg-surface p-1 shadow-xs', className)}
    >
      <time dateTime={now.toISOString()} className="flex items-baseline gap-1.5 px-3 text-sm">
        <span className="font-medium tabular-nums">{timeFmt.format(now)}</span>
        <span className="text-muted">{capitalizeFirst(dateFmt.format(now))}</span>
      </time>

      <Divider />

      {company && (
        <>
          <Dialog {...bind('export')}>
            <DialogTrigger className={cn(iconButton, 'h-8 gap-1.5 px-3 text-sm font-medium')}>
              <Download className="size-4" /> Exportar
            </DialogTrigger>
            {open === 'export' && <ExportDialog onDone={() => setOpen(null)} />}
          </Dialog>
          <Divider />
        </>
      )}

      <Dialog {...bind('settings')}>
        <DialogTrigger aria-label="Configurações" title="Configurações" className={cn(iconButton, 'size-8')}>
          <Settings className="size-4" />
        </DialogTrigger>
        {open === 'settings' && <SettingsDialog />}
      </Dialog>

      <Dialog {...bind('profile')}>
        <DialogTrigger aria-label="Ver perfil" title="Ver perfil" className={cn(iconButton, 'size-8')}>
          <Avatar name={displayName(me.person)} />
        </DialogTrigger>
        {open === 'profile' && <ProfileDialog />}
      </Dialog>
    </div>
  );
}

function Divider() {
  return <span aria-hidden className="mx-0.5 h-5 w-px bg-border" />;
}
