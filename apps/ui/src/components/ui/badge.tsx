import type { HTMLAttributes } from 'react';
import { cn } from '@/lib/cn';

const tones = {
  neutral: 'bg-bg text-muted border-border',
  brand: 'bg-brand-soft text-brand-light border-transparent',
  warning: 'bg-warning-soft text-warning border-transparent',
  ok: 'bg-ok-soft text-ok border-transparent',
};

type BadgeProps = HTMLAttributes<HTMLSpanElement> & { tone?: keyof typeof tones };

export function Badge({ tone = 'neutral', className, ...props }: BadgeProps) {
  return (
    <span
      className={cn('inline-flex items-center rounded-badge border px-2 py-0.5 text-xs font-medium', tones[tone], className)}
      {...props}
    />
  );
}
