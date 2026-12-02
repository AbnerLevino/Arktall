import { Bell, Check, Globe, Palette, type LucideIcon } from 'lucide-react';
import type { ReactNode } from 'react';
import { Badge } from '@/components/ui/badge';
import { DialogContent } from '@/components/ui/dialog';
import { cn } from '@/lib/cn';
import { THEMES, setTheme, useTheme } from '@/lib/theme';

/** Configurações pessoais. Cada opção só ganha controle quando existe de fato; as outras mostram o que vale hoje. */
export function SettingsDialog() {
  return (
    <DialogContent title="Configurações" description="Preferências da sua conta neste computador.">
      <div className="flex flex-col gap-4">
        <Appearance />
        <ul className="divide-y divide-border rounded-field border border-border">
          <Setting icon={Globe} title="Idioma" description="Idioma das telas e dos arquivos exportados.">
            <Badge>Português (Brasil)</Badge>
          </Setting>
          <Setting icon={Bell} title="Notificações" description="Avisos do Início no sistema operacional.">
            <Badge>em breve</Badge>
          </Setting>
        </ul>
      </div>
    </DialogContent>
  );
}

/** Aparência: um cartão por tema, com a amostra das cores (fundo, card, marca). Trocar aplica na hora. */
function Appearance() {
  const theme = useTheme();
  return (
    <section aria-labelledby="appearance-title" className="rounded-field border border-border p-3">
      <div className="mb-3 flex items-center gap-3">
        <span className="flex size-8 shrink-0 items-center justify-center rounded-icon bg-elevated text-brand-light">
          <Palette className="size-4" />
        </span>
        <div>
          <p id="appearance-title" className="text-sm font-medium">
            Aparência
          </p>
          <p className="text-xs text-muted">Cores das telas neste computador.</p>
        </div>
      </div>
      <div role="radiogroup" aria-labelledby="appearance-title" className="grid grid-cols-2 gap-2">
        {THEMES.map((t) => {
          const selected = t.id === theme;
          return (
            <button
              key={t.id}
              type="button"
              role="radio"
              aria-checked={selected}
              onClick={() => setTheme(t.id)}
              className={cn(
                'flex flex-col gap-2 rounded-field border p-2 text-left outline-none transition-colors focus-visible:ring-2 focus-visible:ring-brand',
                selected ? 'border-brand bg-brand-soft' : 'border-border hover:bg-select-hover',
              )}
            >
              <ThemeSwatch colors={t.swatch} />
              <span className="flex items-center gap-1.5 text-sm font-medium">
                {t.label}
                {selected && <Check className="size-3.5 text-brand-light" />}
              </span>
              <span className="-mt-1.5 text-xs text-muted">{t.description}</span>
            </button>
          );
        })}
      </div>
    </section>
  );
}

/** Miniatura do tema: fundo, um card por cima e um "botão" na cor da marca. Cores fixas de propósito (é amostra). */
function ThemeSwatch({ colors: [bg, surface, brand] }: { colors: readonly [string, string, string] }) {
  return (
    <span aria-hidden className="flex h-12 items-end gap-1.5 rounded-item border border-border p-1.5" style={{ background: bg }}>
      <span className="h-full flex-1 rounded-[4px]" style={{ background: surface, boxShadow: '0 0 0 1px rgb(0 0 0 / 0.08)' }} />
      <span className="h-3 w-6 rounded-[3px]" style={{ background: brand }} />
    </span>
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
