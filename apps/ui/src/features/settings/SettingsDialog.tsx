import { Bell, Check, Globe, Palette, type LucideIcon } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { Badge } from '@/components/ui/badge';
import { DialogContent } from '@/components/ui/dialog';
import { cn } from '@/lib/cn';
import { THEMES, setTheme, useTheme, type ThemePreview as Preview } from '@/lib/theme';

/**
 * Configurações pessoais (deste computador): menu de seções à esquerda, conteúdo da seção à direita. A seção escolhida
 * vale enquanto o modal está aberto (cada abertura começa na Aparência). No celular, o menu vira uma linha de abas.
 * As configurações da empresa não moram aqui: ficam em Organização → Empresa (outro dono, outro papel).
 */

type SectionId = 'appearance' | 'language' | 'notifications';

const SECTIONS: { id: SectionId; label: string; icon: LucideIcon; soon?: boolean }[] = [
  { id: 'appearance', label: 'Aparência', icon: Palette },
  { id: 'language', label: 'Idioma', icon: Globe },
  { id: 'notifications', label: 'Notificações', icon: Bell, soon: true },
];

export function SettingsDialog() {
  const [section, setSection] = useState<SectionId>('appearance');

  return (
    <DialogContent title="Configurações" description="Preferências da sua conta neste computador." size="lg" className="p-5">
      <div className="flex flex-col gap-4 sm:flex-row sm:gap-5">
        <nav aria-label="Seções das configurações" className="shrink-0 sm:w-48">
          <p className="mb-1.5 hidden px-3 text-[11px] font-semibold uppercase tracking-wider text-muted sm:block">Pessoal</p>
          <ul className="flex gap-1 overflow-x-auto sm:flex-col sm:gap-0.5">
            {SECTIONS.map((s) => {
              const Icon = s.icon;
              const active = s.id === section;
              return (
                <li key={s.id} className="shrink-0">
                  <button
                    type="button"
                    disabled={s.soon}
                    aria-current={active ? 'page' : undefined}
                    onClick={() => setSection(s.id)}
                    className={cn(
                      'flex h-8 w-full items-center gap-2 rounded-full px-3 text-sm outline-none transition-colors focus-visible:ring-2 focus-visible:ring-brand',
                      active
                        ? 'bg-select-active font-medium text-select-fg ring-1 ring-inset ring-brand/30 [&_svg]:text-brand-light'
                        : 'text-text hover:bg-select-hover',
                      s.soon && 'cursor-not-allowed text-muted/70 hover:bg-transparent',
                    )}
                  >
                    <Icon className="size-4 shrink-0" />
                    <span className="whitespace-nowrap">{s.label}</span>
                    {s.soon && <Badge className="ml-auto whitespace-nowrap rounded-full px-1.5 py-0 text-[10px]">em breve</Badge>}
                  </button>
                </li>
              );
            })}
          </ul>
        </nav>

        <div className="min-h-[22rem] min-w-0 flex-1 sm:border-l sm:border-border sm:pl-5">
          {section === 'appearance' && <Appearance />}
          {section === 'language' && <Language />}
        </div>
      </div>
    </DialogContent>
  );
}

function SectionHeader({ id, title, description }: { id: string; title: string; description: string }) {
  return (
    <div className="mb-3">
      <h3 id={id} className="text-sm font-semibold">
        {title}
      </h3>
      <p className="text-xs text-muted">{description}</p>
    </div>
  );
}

/** Aparência: um cartão por tema, com a miniatura da tela naquele tema. Trocar aplica na hora. */
function Appearance() {
  const theme = useTheme();
  return (
    <section>
      <SectionHeader id="appearance-title" title="Aparência" description="Cores das telas neste computador. Muda na hora." />
      <div role="radiogroup" aria-labelledby="appearance-title" className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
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
                'group flex flex-col gap-2 rounded-card border p-1.5 pb-2 text-left outline-none transition-all focus-visible:ring-2 focus-visible:ring-brand',
                selected ? 'border-brand ring-1 ring-brand' : 'border-border hover:border-border-active hover:bg-select-hover',
              )}
            >
              <ThemeMiniature colors={t.preview} />
              <span className="flex items-start gap-2 px-1.5">
                <span
                  aria-hidden
                  className={cn(
                    'mt-0.5 flex size-3.5 shrink-0 items-center justify-center rounded-full border',
                    selected ? 'border-brand bg-brand text-brand-fg' : 'border-border-active',
                  )}
                >
                  {selected && <Check className="size-2.5" strokeWidth={3} />}
                </span>
                <span className="min-w-0">
                  <span className="block text-sm font-medium leading-tight">{t.label}</span>
                  <span className="block text-xs text-muted">{t.description}</span>
                </span>
              </span>
            </button>
          );
        })}
      </div>
    </section>
  );
}

/**
 * Miniatura da tela no tema: barra de apps, menu lateral com o item ativo e um card com título, linhas e botão na cor
 * da marca. Cores fixas de propósito (mostra um tema que pode não ser o aplicado).
 */
function ThemeMiniature({ colors: c }: { colors: Preview }) {
  const line = (w: string, color = c.muted) => <span className="block h-[3px] rounded-full" style={{ width: w, background: color }} />;
  return (
    <span aria-hidden className="flex h-20 gap-1 overflow-hidden rounded-[9px] p-1" style={{ background: c.bg, boxShadow: `inset 0 0 0 1px ${c.border}` }}>
      {/* barra de apps */}
      <span className="flex w-3.5 flex-col items-center gap-1 rounded-[5px] py-1" style={{ background: c.surface, boxShadow: `inset 0 0 0 1px ${c.border}` }}>
        <span className="size-1.5 rounded-full" style={{ background: c.text }} />
        <span className="size-2 rounded-[3px]" style={{ background: c.active, boxShadow: `inset 0 0 0 1px ${c.brand}` }} />
        <span className="size-1.5 rounded-full" style={{ background: c.muted }} />
      </span>
      {/* menu lateral */}
      <span className="flex w-10 flex-col gap-1 rounded-[5px] p-1" style={{ background: c.surface, boxShadow: `inset 0 0 0 1px ${c.border}` }}>
        {line('70%')}
        <span className="block h-[7px] rounded-full" style={{ background: c.active, boxShadow: `inset 0 0 0 1px ${c.brand}55` }} />
        {line('60%')}
        {line('80%')}
      </span>
      {/* conteúdo: um card */}
      <span className="flex flex-1 flex-col gap-1 p-1">
        {line('45%', c.text)}
        <span className="flex flex-1 flex-col gap-1 rounded-[5px] p-1.5" style={{ background: c.surface, boxShadow: `inset 0 0 0 1px ${c.border}` }}>
          {line('60%', c.text)}
          {line('85%')}
          {line('70%')}
          <span className="mt-auto block h-2 w-7 self-end rounded-full" style={{ background: c.brand }} />
        </span>
      </span>
    </span>
  );
}

function Language() {
  return (
    <section>
      <SectionHeader id="language-title" title="Idioma" description="Idioma das telas e dos arquivos exportados." />
      <Option selected title="Português (Brasil)" description="Único idioma por enquanto." />
    </section>
  );
}

function Option({ selected, title, description }: { selected?: boolean; title: string; description: ReactNode }) {
  return (
    <div className={cn('flex items-start gap-2.5 rounded-card border px-3 py-2.5', selected ? 'border-brand ring-1 ring-brand' : 'border-border')}>
      <span
        aria-hidden
        className={cn('mt-0.5 flex size-3.5 shrink-0 items-center justify-center rounded-full border', selected ? 'border-brand bg-brand text-brand-fg' : 'border-border-active')}
      >
        {selected && <Check className="size-2.5" strokeWidth={3} />}
      </span>
      <span>
        <span className="block text-sm font-medium leading-tight">{title}</span>
        <span className="block text-xs text-muted">{description}</span>
      </span>
    </div>
  );
}
