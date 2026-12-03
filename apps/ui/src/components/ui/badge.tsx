import type { HTMLAttributes } from 'react';
import { cn } from '@/lib/cn';

// Selos sem contorno: só o fundo suave diz o tom (borda em cada selo somava ruído à tela).
const tones = {
  neutral: 'bg-elevated text-muted',
  brand: 'bg-brand-soft text-brand-light',
  warning: 'bg-warning-soft text-warning',
  ok: 'bg-ok-soft text-ok',
};

type BadgeProps = HTMLAttributes<HTMLSpanElement> & { tone?: keyof typeof tones };

export function Badge({ tone = 'neutral', className, ...props }: BadgeProps) {
  return (
    <span
      className={cn('inline-flex items-center rounded-badge px-2 py-0.5 text-xs font-medium', tones[tone], className)}
      {...props}
    />
  );
}
