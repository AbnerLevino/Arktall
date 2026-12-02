// Escolha do layout de navegação (laboratório), em Configurações → Aparência. Um cartão por layout, com o esquema da
// estrutura, no mesmo padrão dos cartões de tema. Trocar aplica na hora: o Shell só reorganiza as peças em volta da
// tela aberta. Não é tema: muda a distribuição da navegação, não as cores.

import { Check } from 'lucide-react';
import { cn } from '@/lib/cn';
import { NAV_LAYOUTS, setNavLayout, useNavLayout, type NavLayout } from './navigationLayout';

export function LayoutOptions({ labelledBy }: { labelledBy: string }) {
  const current = useNavLayout();
  return (
    <div role="radiogroup" aria-labelledby={labelledBy} className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
      {NAV_LAYOUTS.map((l) => {
        const selected = l.id === current.id;
        return (
          <button
            key={l.id}
            type="button"
            role="radio"
            aria-checked={selected}
            aria-label={`${l.number} — ${l.label}`}
            onClick={() => setNavLayout(l.id)}
            className={cn(
              'group flex flex-col gap-2 rounded-card border p-1.5 pb-2 text-left outline-none transition-all focus-visible:ring-2 focus-visible:ring-brand',
              selected ? 'border-brand ring-1 ring-brand' : 'border-border hover:border-border-active hover:bg-select-hover',
            )}
          >
            <LayoutMiniature layout={l} />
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
                <span className="flex items-baseline gap-1.5">
                  <span className="text-[11px] font-semibold tabular-nums text-muted">{l.number}</span>
                  <span className="text-sm font-medium leading-tight">{l.label}</span>
                </span>
                <span className="block text-xs text-muted">{l.description}</span>
              </span>
            </span>
          </button>
        );
      })}
    </div>
  );
}

/**
 * Esquema da estrutura de cada layout, nas cores do tema aplicado: navegação global (barra ou cabeçalho), navegação do
 * app (menu lateral, menu recolhível, abas ou trilha) e o conteúdo como um card.
 */
function LayoutMiniature({ layout }: { layout: NavLayout }) {
  const block = 'rounded-[5px] bg-surface ring-1 ring-inset ring-border';
  const line = (w: string, color = 'bg-border-active') => <span className={cn('block h-[3px] rounded-full', color)} style={{ width: w }} />;
  const activeItem = 'block h-[7px] rounded-full bg-select-active ring-1 ring-inset ring-brand/50';

  return (
    <span aria-hidden className="flex h-20 flex-col gap-1 overflow-hidden rounded-[9px] bg-bg p-1 ring-1 ring-inset ring-border">
      {layout.global === 'header' && (
        <span className={cn(block, 'flex h-3.5 shrink-0 items-center gap-1.5 px-1.5')}>
          <span className="size-1.5 rounded-full bg-text" />
          {line('10px')}
          <span className="h-[5px] w-3.5 rounded-full bg-select-active ring-1 ring-inset ring-brand/60" />
          <span className="ml-auto size-1.5 rounded-full bg-border-active" />
        </span>
      )}
      <span className="flex min-h-0 flex-1 gap-1">
        {layout.global === 'rail' && (
          <span className={cn(block, 'flex w-3.5 shrink-0 flex-col items-center gap-1 py-1')}>
            <span className="size-1.5 rounded-full bg-text" />
            <span className="size-2 rounded-[3px] bg-select-active ring-1 ring-inset ring-brand" />
            <span className="size-1.5 rounded-full bg-border-active" />
          </span>
        )}
        {layout.app === 'sidebar' && (
          <span className={cn(block, 'flex w-10 shrink-0 flex-col gap-1 p-1')}>
            {line('70%')}
            <span className={activeItem} />
            {line('60%')}
            {line('80%')}
          </span>
        )}
        {layout.app === 'collapsible' && (
          <>
            <span className={cn(block, 'flex w-4 shrink-0 flex-col items-center gap-1 py-1')}>
              <span className="size-1.5 rounded-full bg-border-active" />
              <span className="h-[7px] w-2.5 rounded-full bg-select-active ring-1 ring-inset ring-brand/50" />
              <span className="size-1.5 rounded-full bg-border-active" />
            </span>
            {/* onde o menu se abre */}
            <span className="-ml-1 w-5 shrink-0 rounded-r-[5px] border border-l-0 border-dashed border-border-active" />
          </>
        )}
        <span className="flex min-w-0 flex-1 flex-col gap-1 p-0.5">
          {layout.app === 'tabs' && (
            <span className="flex shrink-0 items-end gap-1.5 border-b border-border pb-[3px]">
              {line('9px')}
              <span className="relative block h-[3px] w-3.5 rounded-full bg-text after:absolute after:inset-x-0 after:-bottom-[5px] after:h-[2px] after:rounded-full after:bg-brand" />
              {line('9px')}
              {line('9px')}
            </span>
          )}
          {layout.app === 'trail' && (
            <span className="flex shrink-0 items-center gap-1 py-[1px] text-[7px] leading-none text-muted">
              {line('8px', 'bg-brand/70')}›{line('11px')}›{line('9px', 'bg-text')}
            </span>
          )}
          <span className={cn(block, 'flex flex-1 flex-col gap-1 p-1.5')}>
            {line('55%', 'bg-text')}
            {line('85%')}
            {line('70%')}
          </span>
        </span>
      </span>
    </span>
  );
}
