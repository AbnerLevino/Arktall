import { clsx, type ClassValue } from 'clsx';
import { extendTailwindMerge } from 'tailwind-merge';

// O tailwind-merge precisa conhecer os tokens próprios de index.css: sem isso, `text-item` (tamanho de letra) seria
// tomado por cor e descartado ao lado de `text-text`, e os raios por elemento poderiam brigar entre si.
const twMerge = extendTailwindMerge({
  extend: {
    theme: {
      text: ['item'],
      radius: ['card', 'button', 'field', 'menu', 'item', 'badge', 'icon', 'select', 'dropdown'],
    },
  },
});

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}
