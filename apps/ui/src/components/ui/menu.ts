// Padrão único dos dropdowns do Arktall (menus de ação, seletor de empresa, conta e campos de seleção):
// caixa bem arredondada (14px) com 6px de respiro por dentro; item arredondado em 8px (concêntrico: 14 − 6), sem
// encostar na borda; hover/teclado em menu-hover (mais claro que o fundo no escuro); o item escolhido (seletor) fica
// com o mesmo formato, em brand-soft. Mudou aqui, mudou em todos.

export const menuContent =
  'z-50 min-w-56 overflow-hidden rounded-[14px] border border-border bg-menu-bg p-1.5 text-text shadow-lg shadow-shade/30 data-[state=open]:animate-[fade-in_120ms_ease-out]';

export const menuItem =
  'relative flex cursor-default select-none items-center gap-2 rounded-lg px-2.5 py-1.5 text-sm outline-none transition-colors data-[highlighted]:bg-menu-hover data-[disabled]:pointer-events-none data-[disabled]:opacity-50';

export const menuLabel = 'px-2.5 py-1.5 text-xs font-medium text-muted';

export const menuSeparator = '-mx-1.5 my-1.5 h-px bg-border';
