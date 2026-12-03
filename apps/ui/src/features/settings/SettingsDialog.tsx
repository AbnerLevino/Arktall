import { Bell, Check, FlaskConical, Palette, Server, SlidersHorizontal, type LucideIcon } from 'lucide-react';
import { useState, useSyncExternalStore } from 'react';
import { DATA_SOURCE, DATA_SOURCE_SWITCHABLE, setDataSource, type DataSource } from '@/api/mode';
import { Field, Select } from '@/components/ui/field';
import { Badge } from '@/components/ui/badge';
import { DialogContent } from '@/components/ui/dialog';
import { navItem } from '@/components/ui/selection';
import { cn } from '@/lib/cn';
import { THEMES, setTheme, useTheme, type ThemePreview as Preview } from '@/lib/theme';
import { LayoutOptions } from '@/shell/LayoutOptions';

/**
 * Configurações pessoais (deste computador): menu de seções à esquerda, conteúdo da seção à direita. A seção escolhida
 * vale enquanto o modal está aberto (cada abertura começa em Geral). No celular, o menu vira uma linha de abas.
 * As configurações da empresa não moram aqui: ficam em Organização → Empresa (outro dono, outro papel).
 */

type SectionId = 'general' | 'appearance' | 'notifications';

const SECTIONS: { id: SectionId; label: string; icon: LucideIcon; soon?: boolean }[] = [
  { id: 'general', label: 'Geral', icon: SlidersHorizontal },
  { id: 'appearance', label: 'Aparência', icon: Palette },
  { id: 'notifications', label: 'Notificações', icon: Bell, soon: true },
];

// A seção escolhida mora fora do componente: trocar o layout de navegação (Aparência) pode levar a pílula para o
// cabeçalho e remontar este modal, e a pessoa tem que continuar em Aparência. Cada abertura nova volta para Geral.
let currentSection: SectionId = 'general';
const sectionListeners = new Set<() => void>();

function setSection(id: SectionId) {
  currentSection = id;
  sectionListeners.forEach((l) => l());
}

export function resetSettingsSection() {
  setSection('general');
}

function useSection(): SectionId {
  return useSyncExternalStore(
    (l) => {
      sectionListeners.add(l);
      return () => sectionListeners.delete(l);
    },
    () => currentSection,
  );
}

export function SettingsDialog() {
  const section = useSection();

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
                    className={navItem(active, cn('w-full', s.soon && 'cursor-not-allowed text-muted/70 hover:bg-transparent'))}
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

        <div className="max-h-[calc(100dvh-12rem)] min-h-[22rem] min-w-0 flex-1 overflow-y-auto sm:border-l sm:border-border sm:pl-5 sm:pr-1">
          {section === 'general' && <General />}
          {section === 'appearance' && <Appearance />}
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

/**
 * Aparência: tema (cores) e, em fase de laboratório, o layout de navegação (onde ficam os menus). Um cartão por opção,
 * com a miniatura; trocar aplica na hora, sem perder a tela aberta.
 */
function Appearance() {
  return (
    <div className="flex flex-col gap-6">
      <Themes />
      <DataSourceOption />
      <section>
        <SectionHeader
          id="navigation-title"
          title="Navegação"
          description="Experimento: onde ficam os menus do Arktall. Muda na hora e a tela aberta continua onde está."
        />
        <LayoutOptions labelledBy="navigation-title" />
      </section>
    </div>
  );
}

const DATA_SOURCES: { id: DataSource; label: string; description: string; icon: LucideIcon }[] = [
  { id: 'mock', label: 'Dados simulados', description: 'Exemplos no navegador, sem backend. Para cuidar do visual.', icon: FlaskConical },
  { id: 'real', label: 'Backend real', description: 'O servidor na porta 8080, com login e banco de verdade.', icon: Server },
];

/**
 * De onde vêm os dados (DEC-RH-82). Só em desenvolvimento: o build de produção usa sempre o backend. Trocar recarrega
 * a página, porque os dados simulados só ligam ou desligam no carregamento.
 */
function DataSourceOption() {
  if (!DATA_SOURCE_SWITCHABLE) return null;
  return (
    <section>
      <SectionHeader
        id="data-source-title"
        title="Dados"
        description="Só no desenvolvimento. Trocar recarrega a página e volta para o início."
      />
      <div role="radiogroup" aria-labelledby="data-source-title" className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
        {DATA_SOURCES.map((d) => {
          const selected = d.id === DATA_SOURCE;
          const Icon = d.icon;
          return (
            <button
              key={d.id}
              type="button"
              role="radio"
              aria-checked={selected}
              onClick={() => !selected && setDataSource(d.id)}
              className={cn(
                'flex items-start gap-3 rounded-card border p-3 text-left outline-none transition-all focus-visible:ring-2 focus-visible:ring-brand',
                selected ? 'border-brand ring-1 ring-brand' : 'border-border hover:border-border-active hover:bg-select-hover',
              )}
            >
              <span
                aria-hidden
                className={cn(
                  'flex size-8 shrink-0 items-center justify-center rounded-full',
                  selected ? 'bg-brand text-brand-fg' : 'bg-elevated text-muted',
                )}
              >
                {selected ? <Check className="size-4" strokeWidth={3} /> : <Icon className="size-4" />}
              </span>
              <span className="min-w-0">
                <span className="block text-sm font-medium leading-tight">{d.label}</span>
                <span className="block text-xs text-muted">{d.description}</span>
              </span>
            </button>
          );
        })}
      </div>
    </section>
  );
}

/** Um cartão por tema, com a miniatura da tela naquele tema. */
function Themes() {
  const theme = useTheme();
  return (
    <section>
      <SectionHeader id="appearance-title" title="Tema" description="Cores das telas neste computador. Muda na hora." />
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

/** Geral: idioma (só português por enquanto, mas já no seletor padrão para quando vierem outros). */
function General() {
  const [language, setLanguage] = useState('pt-BR');
  return (
    <section>
      <SectionHeader id="general-title" title="Geral" description="Preferências básicas da sua conta." />
      <Field label="Idioma" hint="Idioma das telas e dos arquivos exportados. Só português por enquanto.">
        <Select className="h-9 w-52 rounded-select pl-4 pr-3 text-item" value={language} onChange={(e) => setLanguage(e.target.value)}>
          <option value="pt-BR">Português (Brasil)</option>
        </Select>
      </Field>
    </section>
  );
}
