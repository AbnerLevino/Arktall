import { Bell, Globe, Palette, type LucideIcon } from 'lucide-react';
import type { ReactNode } from 'react';
import { Badge } from '@/components/ui/badge';
import { DialogContent } from '@/components/ui/dialog';

/** Configurações pessoais. Por enquanto só mostra o que vale hoje; cada opção ganha controle quando existir de fato. */
export function SettingsDialog() {
  return (
    <DialogContent title="Configurações" description="Preferências da sua conta neste computador.">
      <ul className="divide-y divide-border rounded-field border border-border">
        <Setting icon={Palette} title="Tema" description="Escuro. O tema claro terá paleta própria.">
          <Badge tone="brand">Escuro</Badge>
        </Setting>
        <Setting icon={Globe} title="Idioma" description="Idioma das telas e dos arquivos exportados.">
          <Badge>Português (Brasil)</Badge>
        </Setting>
        <Setting icon={Bell} title="Notificações" description="Avisos do Início no sistema operacional.">
          <Badge>em breve</Badge>
        </Setting>
      </ul>
    </DialogContent>
  );
}

function Setting({ icon: Icon, title, description, children }: { icon: LucideIcon; title: string; description: string; children: ReactNode }) {
  return (
    <li className="flex items-center gap-3 px-3 py-3">
      <span className="flex size-8 shrink-0 items-center justify-center rounded-icon bg-elevated text-brand-light">
        <Icon className="size-4" />
      </span>
      <div className="min-w-0 flex-1">
        <p className="text-sm font-medium">{title}</p>
        <p className="text-xs text-muted">{description}</p>
      </div>
      {children}
    </li>
  );
}
