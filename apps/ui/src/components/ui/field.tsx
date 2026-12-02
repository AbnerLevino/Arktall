import * as S from '@radix-ui/react-select';
import { Check, ChevronDown, ChevronUp } from 'lucide-react';
import {
  Children,
  isValidElement,
  type ChangeEvent,
  type FocusEvent,
  type InputHTMLAttributes,
  type ReactElement,
  type ReactNode,
  type SelectHTMLAttributes,
  type TextareaHTMLAttributes,
} from 'react';
import { cn } from '@/lib/cn';
import { menuContent, menuItem } from './selection';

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

// O Radix não aceita "" como valor de item; a opção vazia ("Selecione", "Definir depois") vira este marcador por dentro.
const EMPTY = '__empty__';

interface OptionDef {
  value: string;
  label: ReactNode;
  disabled?: boolean;
}

/** Lê as <option> filhas (inclusive de listas e fragmentos) para montar os itens do seletor. */
function readOptions(children: ReactNode): OptionDef[] {
  const out: OptionDef[] = [];
  Children.forEach(children, (child) => {
    if (!isValidElement(child)) return;
    const el = child as ReactElement<{ value?: string | number; children?: ReactNode; disabled?: boolean }>;
    if (el.type === 'option') {
      const v = el.props.value ?? (typeof el.props.children === 'string' ? el.props.children : '');
      out.push({ value: String(v) === '' ? EMPTY : String(v), label: el.props.children, disabled: el.props.disabled });
    } else if (el.props.children) {
      out.push(...readOptions(el.props.children));
    }
  });
  return out;
}

/**
 * Campo de seleção no padrão dos dropdowns do Arktall (components/ui/menu.ts). Mesma API do <select> nativo — value,
 * onChange(e.target.value), onBlur e <option> como filhos —, mas a lista aberta é desenhada pelo app (o <select>
 * nativo abre a lista do sistema operacional, que não aceita estilo). O onBlur dispara quando a lista fecha.
 */
export function Select({
  className,
  children,
  value,
  onChange,
  onBlur,
  name,
  disabled,
  id,
  placeholder = 'Selecione',
  ...aria
}: Omit<SelectHTMLAttributes<HTMLSelectElement>, 'value'> & { value?: string | number | null; placeholder?: string }) {
  const options = readOptions(children);
  const current = value === '' || value == null ? (options.some((o) => o.value === EMPTY) ? EMPTY : undefined) : String(value);

  return (
    <S.Root
      value={current}
      name={name}
      disabled={disabled}
      onValueChange={(v) =>
        onChange?.({ target: { value: v === EMPTY ? '' : v, name }, currentTarget: { value: v === EMPTY ? '' : v, name } } as unknown as ChangeEvent<HTMLSelectElement>)
      }
      onOpenChange={(open) => !open && onBlur?.({} as FocusEvent<HTMLSelectElement>)}
    >
      <S.Trigger
        id={id}
        data-name={name}
        aria-invalid={aria['aria-invalid']}
        aria-required={aria['aria-required']}
        aria-label={aria['aria-label']}
        className={cn(
          control,
          'group flex h-10 items-center justify-between gap-2 text-left data-[placeholder]:text-muted/60 aria-[invalid=true]:border-warning/70 data-[state=open]:border-border-active',
          className,
        )}
      >
        <span className="min-w-0 truncate">
          <S.Value placeholder={placeholder} />
        </span>
        <S.Icon asChild>
          <ChevronDown className="size-4 shrink-0 text-muted transition-transform group-data-[state=open]:rotate-180" />
        </S.Icon>
      </S.Trigger>
      <S.Portal>
        <S.Content
          position="popper"
          sideOffset={6}
          className={cn(menuContent, 'max-h-[min(var(--radix-select-content-available-height),20rem)] min-w-[var(--radix-select-trigger-width)]')}
        >
          <S.ScrollUpButton className="flex h-5 items-center justify-center text-muted">
            <ChevronUp className="size-3.5" />
          </S.ScrollUpButton>
          <S.Viewport>
            {options.map((o) => (
              <S.Item key={o.value} value={o.value} disabled={o.disabled} className={cn(menuItem, 'pr-8 data-[state=checked]:bg-brand-soft data-[state=checked]:font-medium data-[state=checked]:data-[highlighted]:bg-menu-hover')}>
                <S.ItemText>{o.label}</S.ItemText>
                <S.ItemIndicator className="absolute right-3 inline-flex">
                  <Check className="size-3.5 text-brand-light" />
                </S.ItemIndicator>
              </S.Item>
            ))}
          </S.Viewport>
          <S.ScrollDownButton className="flex h-5 items-center justify-center text-muted">
            <ChevronDown className="size-3.5" />
          </S.ScrollDownButton>
        </S.Content>
      </S.Portal>
    </S.Root>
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
