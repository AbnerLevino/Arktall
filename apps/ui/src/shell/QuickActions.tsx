import { Download, Settings } from 'lucide-react';
import { useEffect, useState, useSyncExternalStore } from 'react';
import { Avatar } from '@/components/Avatar';
import { Dialog, DialogTrigger } from '@/components/ui/dialog';
import { ExportDialog } from '@/features/export/ExportDialog';
import { ProfileDialog } from '@/features/profile/ProfileDialog';
import { resetSettingsSection, SettingsDialog } from '@/features/settings/SettingsDialog';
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

type OpenDialog = 'export' | 'settings' | 'profile' | null;

// Qual modal da pílula está aberto mora fora do componente: trocar para o layout com cabeçalho global (Configurações →
// Aparência) leva a pílula para o cabeçalho, o que remonta o componente; o modal continua aberto do outro lado.
let openDialog: OpenDialog = null;
const dialogListeners = new Set<() => void>();

function setOpenDialog(value: OpenDialog) {
  openDialog = value;
  dialogListeners.forEach((l) => l());
}

function useOpenDialog(): OpenDialog {
  return useSyncExternalStore(
    (l) => {
      dialogListeners.add(l);
      return () => dialogListeners.delete(l);
    },
    () => openDialog,
  );
}

/**
 * Pílula da casca, no canto superior direito de toda tela logada: hora e data, exportar, configurações e perfil.
 * Cada botão abre um modal, que só monta enquanto aberto (cada abertura começa do zero e não consulta a API à toa).
 * Exportar só aparece dentro de uma empresa: fora dela (Painel, área pessoal) não há dados de empresa para exportar.
 * `clock="wide"` (cabeçalho global do laboratório): em tela menor, a hora e a data saem para caber a navegação (e, no celular, o texto do Exportar).
 */
export function QuickActions({ className, clock = 'always' }: { className?: string; clock?: 'always' | 'wide' }) {
  const { me, company } = useWorkspace();
  const now = useNow();
  const open = useOpenDialog();
  const setOpen = setOpenDialog;
  const bind = (id: NonNullable<OpenDialog>) => ({
    open: open === id,
    onOpenChange: (v: boolean) => {
      // Cada abertura das Configurações começa em Geral.
      if (v && id === 'settings') resetSettingsSection();
      setOpen(v ? id : null);
    },
  });

  return (
    <div
      className={cn('flex h-10 items-center gap-0.5 rounded-full border border-border bg-surface p-1 shadow-xs', className)}
    >
      <time
        dateTime={now.toISOString()}
        className={cn('flex items-baseline gap-1.5 px-3 text-sm', clock === 'wide' && 'max-lg:hidden')}
      >
        <span className="font-medium tabular-nums">{timeFmt.format(now)}</span>
        <span className="text-muted">{capitalizeFirst(dateFmt.format(now))}</span>
      </time>

      <Divider className={clock === 'wide' ? 'max-lg:hidden' : undefined} />

      {company && (
        <>
          <Dialog {...bind('export')}>
            <DialogTrigger aria-label="Exportar" className={cn(iconButton, 'h-8 gap-1.5 px-3 text-sm font-medium', clock === 'wide' && 'max-md:px-2')}>
              <Download className="size-4" /> <span className={cn(clock === 'wide' && 'max-md:hidden')}>Exportar</span>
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

function Divider({ className }: { className?: string }) {
  return <span aria-hidden className={cn('mx-0.5 h-5 w-px bg-border', className)} />;
}
