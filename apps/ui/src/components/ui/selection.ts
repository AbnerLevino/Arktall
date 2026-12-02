// Padrão GLOBAL de seleção do Arktall (DEC-RH-77). Vale para tudo em que a pessoa escolhe um item numa lista: itens de
// dropdown (menus e campos de seleção), menu lateral dos apps, menu das Configurações. Nenhuma tela escreve hover,
// raio ou tamanho de letra de item solto: usa estas classes. Mudou aqui, mudou no sistema inteiro.
//
//   Item       pílula (rounded-select), letra de 13 px (text-item), 30 px de altura, sem encostar na borda da caixa
//   Hover      menu-hover — mais claro que o fundo no escuro; areia suave nos temas claros
//   Ativo      select-active com contorno na marca e ícone em brand-light (onde estou / o que está escolhido)
//   Dropdown   caixa rounded-dropdown com 6 px de respiro por dentro (raio concêntrico ao da pílula)

import { cn } from '@/lib/cn';

/** Base de todo item selecionável (sem cor de estado). */
export const selectionItem =
  'flex items-center gap-2 rounded-select px-3 py-1.5 text-item outline-none transition-colors focus-visible:ring-2 focus-visible:ring-brand';

/** Hover do item (mouse). */
export const selectionHover = 'hover:bg-menu-hover';

/** Item ativo: onde a pessoa está ou o que está escolhido. */
export const selectionActive = 'bg-select-active font-medium text-select-fg ring-1 ring-inset ring-brand/30 [&_svg]:text-brand-light';

/** Item de navegação (menu lateral, menu das Configurações): ativo ou com hover. */
export function navItem(active: boolean, className?: string) {
  return cn(selectionItem, active ? selectionActive : cn('text-text', selectionHover), className);
}

// ---------- Dropdowns (Radix: menu de ações e campo de seleção) ----------

export const menuContent =
  'z-50 min-w-56 overflow-hidden rounded-dropdown border border-border bg-menu-bg p-1.5 text-text shadow-lg shadow-shade/30 data-[state=open]:animate-[fade-in_120ms_ease-out]';

/** Item de dropdown: o Radix marca o item sob o mouse/teclado com data-highlighted (em vez de :hover). */
export const menuItem = cn(
  selectionItem,
  'relative cursor-default select-none focus-visible:ring-0 data-[highlighted]:bg-menu-hover data-[disabled]:pointer-events-none data-[disabled]:opacity-50',
);

export const menuLabel = 'px-3 py-1.5 text-[11px] font-medium text-muted';

export const menuSeparator = '-mx-1.5 my-1.5 h-px bg-border';
