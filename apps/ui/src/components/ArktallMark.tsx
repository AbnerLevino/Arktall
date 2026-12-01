import type { SVGProps } from 'react';

/**
 * Símbolo da Arktall (as duas lâminas do logo), vetorizado do arquivo do fundador. Usa `currentColor`: a cor vem do
 * texto em volta (branco na barra de apps). O nome ao lado é texto, não imagem, para ficar nítido em qualquer tela.
 */
export function ArktallMark(props: SVGProps<SVGSVGElement>) {
  return (
    <svg viewBox="0 0 470 470" fill="currentColor" aria-hidden="true" {...props}>
      <path d="M0 167 203 1 68 468Z" />
      <path d="M218 1 469 464 140 303Z" />
    </svg>
  );
}
