import * as D from '@radix-ui/react-dialog';
import { X } from 'lucide-react';
import type { ReactNode } from 'react';
import { cn } from '@/lib/cn';

// Modal padrão do Arktall: Radix cuida de foco preso, Esc, clique fora e leitores de tela.
// Tamanhos: `md` para modais de conteúdo (perfil); `sm` para ações curtas (exportar); `lg` para modal com menu de
// seções à esquerda (configurações).

const sizes = {
  sm: 'max-w-sm',
  md: 'max-w-lg',
  lg: 'max-w-3xl',
};

export const Dialog = D.Root;
export const DialogTrigger = D.Trigger;
export const DialogClose = D.Close;

export function DialogContent({
  title,
  description,
  size = 'md',
  className,
  children,
}: {
  title: string;
  description?: ReactNode;
  size?: keyof typeof sizes;
  className?: string;
  children: ReactNode;
}) {
  return (
    <D.Portal>
      <D.Overlay className="fixed inset-0 z-50 bg-shade/50 backdrop-blur-sm data-[state=open]:animate-[fade-in_150ms_ease-out]" />
      <D.Content
        className={cn(
          'fixed left-1/2 top-1/2 z-50 w-[calc(100%-2rem)] -translate-x-1/2 -translate-y-1/2 rounded-card border border-border bg-surface p-6 text-text shadow-2xl shadow-shade/50 outline-none data-[state=open]:animate-[dialog-in_150ms_ease-out]',
          sizes[size],
          className,
        )}
        // Sem descrição, o Radix avisa no console; a ausência é intencional nesses casos.
        {...(description ? {} : { 'aria-describedby': undefined })}
      >
        <div className="mb-5 flex items-start justify-between gap-4">
          <div>
            <D.Title className="text-lg font-semibold">{title}</D.Title>
            {description && <D.Description className="mt-1 text-sm text-muted">{description}</D.Description>}
          </div>
          <D.Close
            aria-label="Fechar"
            className="-mr-2 -mt-1 flex size-8 shrink-0 items-center justify-center rounded-button text-muted outline-none hover:bg-elevated hover:text-text focus-visible:ring-2 focus-visible:ring-brand"
          >
            <X className="size-4" />
          </D.Close>
        </div>
        {children}
      </D.Content>
    </D.Portal>
  );
}
