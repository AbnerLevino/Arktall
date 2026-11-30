import type { InputHTMLAttributes, ReactNode, SelectHTMLAttributes, TextareaHTMLAttributes } from 'react';
import { cn } from '@/lib/cn';

// Campos de formulário do Arktall. Altura 40px (toque confortável no celular), borda que acende no foco.

const control =
  'w-full rounded-field border border-border bg-bg px-3 text-sm text-text outline-none transition-colors placeholder:text-muted/60 focus:border-border-active focus:ring-2 focus:ring-brand/25 disabled:opacity-60';

export function Field({
  label,
  hint,
  error,
  required,
  as = 'label',
  children,
  className,
}: {
  label: string;
  hint?: ReactNode;
  error?: string | null;
  /** Mostra o asterisco de obrigatório ao lado do rótulo. */
  required?: boolean;
  /** `div` para grupos de botões (Choice): dentro de um <label>, o rótulo viraria o nome do primeiro botão. */
  as?: 'label' | 'div';
  children: ReactNode;
  className?: string;
}) {
  const Tag = as;
  return (
    <Tag className={cn('block', className)}>
      <span className="mb-1.5 block text-xs font-medium text-muted">
        {label}
        {required && (
          <span className="ml-0.5 text-brand-light" aria-hidden="true">
            *
          </span>
        )}
      </span>
      {children}
      {error ? (
        <span className="mt-1 block text-xs text-warning">{error}</span>
      ) : (
        hint && <span className="mt-1 block text-xs text-muted">{hint}</span>
      )}
    </Tag>
  );
}

export function Input({ className, ...props }: InputHTMLAttributes<HTMLInputElement>) {
  return <input className={cn(control, 'h-10 aria-[invalid=true]:border-warning/70', className)} {...props} />;
}

export function Select({ className, children, ...props }: SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <select className={cn(control, 'h-10 pr-8 aria-[invalid=true]:border-warning/70', className)} {...props}>
      {children}
    </select>
  );
}

export function Textarea({ className, ...props }: TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return <textarea className={cn(control, 'min-h-20 py-2', className)} {...props} />;
}

/** Escolha entre poucas opções, em botões grandes (melhor que um select no celular). */
export function Choice<T extends string>({
  value,
  options,
  onChange,
  name,
}: {
  value: T | null;
  options: { value: T; label: string }[];
  onChange: (v: T) => void;
  name: string;
}) {
  return (
    <div role="radiogroup" aria-label={name} className="flex flex-wrap gap-2">
      {options.map((o) => (
        <button
          key={o.value}
          type="button"
          role="radio"
          aria-checked={value === o.value}
          onClick={() => onChange(o.value)}
          className={cn(
            'h-10 rounded-field border px-4 text-sm transition-colors',
            value === o.value
              ? 'border-brand bg-brand-soft font-medium text-brand-light'
              : 'border-border bg-bg text-muted hover:border-border-active hover:text-text',
          )}
        >
          {o.label}
        </button>
      ))}
    </div>
  );
}
