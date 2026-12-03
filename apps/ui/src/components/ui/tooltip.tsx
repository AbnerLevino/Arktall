import * as Tip from '@radix-ui/react-tooltip';
import type { ReactNode } from 'react';
import { cn } from '@/lib/cn';

// Balão com o nome de um item que só mostra o ícone (menu do app recolhido). Desenhado num portal, fora da caixa que o
// contém: a lateral tem overflow-hidden e cortaria um balão feito só com CSS. Abre pelo mouse e pelo teclado (foco).

/** Envolve um grupo de balões: o primeiro abre rápido e, passando de um item ao outro, os seguintes abrem na hora. */
export function TooltipProvider({ children }: { children: ReactNode }) {
  return (
    <Tip.Provider delayDuration={150} skipDelayDuration={400}>
      {children}
    </Tip.Provider>
  );
}

/** `disabled`: sem balão (ex.: menu aberto, o nome já está escrito ao lado do ícone). */
export function Tooltip({
  content,
  side = 'right',
  disabled,
  children,
}: {
  content: ReactNode;
  side?: 'top' | 'right' | 'bottom' | 'left';
  disabled?: boolean;
  children: ReactNode;
}) {
  if (disabled) return <>{children}</>;
  return (
    <Tip.Root>
      <Tip.Trigger asChild>{children}</Tip.Trigger>
      <Tip.Portal>
        <Tip.Content
          side={side}
          sideOffset={10}
          className={cn(
            'z-50 flex items-center gap-2 rounded-select border border-border bg-menu-bg px-3 py-1.5 text-item font-medium text-text',
            'shadow-lg shadow-shade/30 animate-[fade-in_100ms_ease-out]',
          )}
        >
          {content}
        </Tip.Content>
      </Tip.Portal>
    </Tip.Root>
  );
}
