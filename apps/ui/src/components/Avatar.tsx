import { initials } from '@/lib/initials';
import { cn } from '@/lib/cn';

const sizes = {
  sm: 'size-7 text-[11px]',
  md: 'size-8 text-xs',
  lg: 'size-16 text-xl',
};

/** Foto de perfil. Enquanto a pessoa não tem foto no backend, mostra as iniciais sobre o primary suave. */
export function Avatar({ name, size = 'md', className }: { name: string; size?: keyof typeof sizes; className?: string }) {
  return (
    <span
      aria-hidden
      className={cn(
        'flex shrink-0 items-center justify-center rounded-full bg-brand-soft font-semibold text-brand-light',
        sizes[size],
        className,
      )}
    >
      {initials(name)}
    </span>
  );
}
