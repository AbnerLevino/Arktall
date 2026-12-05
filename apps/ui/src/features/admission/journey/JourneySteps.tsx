import { ArrowRight, Check, Clock, Lock } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/cn';
import { dueText, isHrAction, nextActionText, partyLabel, stepLabel } from './labels';
import type { Journey, JourneyStep, NextAction, StepCode } from './types';

/**
 * As etapas do caminho, numeradas (DEC-RH-95, DEC-RH-99). Desenha só o que a API manda: PJ vê 4 etapas, CLT vê 6.
 * Com `onSelect`, cada etapa vira botão (o caminho da pessoa, fatia 4); sem, é só leitura.
 */
export function JourneySteps({
  journey,
  selected,
  onSelect,
  className,
}: {
  journey: Journey;
  selected?: StepCode;
  onSelect?: (code: StepCode) => void;
  className?: string;
}) {
  return (
    <ol className={cn('grid gap-2', className)} style={{ gridTemplateColumns: `repeat(${journey.steps.length}, minmax(0, 1fr))` }}>
      {journey.steps.map((step, i) => {
        const content = <StepContent step={step} number={i + 1} current={journey.current === step.code} />;
        const isSelected = selected === step.code;
        const frame = cn(
          'flex h-full w-full flex-col gap-1.5 rounded-field border p-3 text-left',
          isSelected ? 'border-brand bg-brand-soft' : 'border-border',
          step.state === 'NOT_STARTED' && !isSelected && 'opacity-60',
        );
        return (
          <li key={step.code} aria-current={journey.current === step.code ? 'step' : undefined}>
            {onSelect ? (
              <button type="button" className={cn(frame, 'hover:bg-elevated')} onClick={() => onSelect(step.code)} aria-pressed={isSelected}>
                {content}
              </button>
            ) : (
              <div className={frame}>{content}</div>
            )}
          </li>
        );
      })}
    </ol>
  );
}

function StepContent({ step, number, current }: { step: JourneyStep; number: number; current: boolean }) {
  const due = dueText(step.code, step.dueDate);
  return (
    <>
      <span className="flex items-center gap-2">
        <StepMark step={step} number={number} current={current} />
        <span className="truncate text-sm font-medium">{stepLabel[step.code]}</span>
      </span>
      <span className="text-xs text-muted">{stepDetail(step)}</span>
      {due && step.state !== 'DONE' && (
        <span className="inline-flex items-center gap-1 text-xs text-muted">
          <Clock className="size-3" aria-hidden="true" /> {due}
          {step.legalBasis && step.code === 'REGISTRATION' && ` · ${step.legalBasis}`}
        </span>
      )}
    </>
  );
}

function StepMark({ step, number, current }: { step: JourneyStep; number: number; current: boolean }) {
  const base = 'flex size-6 shrink-0 items-center justify-center rounded-full text-xs font-semibold';
  if (step.state === 'DONE') {
    return (
      <span className={cn(base, 'bg-ok-soft text-ok')}>
        <Check className="size-3.5" aria-label="Concluída" />
      </span>
    );
  }
  if (step.state === 'BLOCKED') {
    return (
      <span className={cn(base, 'bg-warning-soft text-warning')}>
        <Lock className="size-3.5" aria-label="Travada" />
      </span>
    );
  }
  return <span className={cn(base, current ? 'bg-brand text-brand-fg' : 'border border-border text-muted')}>{number}</span>;
}

function stepDetail(step: JourneyStep): string {
  switch (step.state) {
    case 'DONE':
      return 'Concluída';
    case 'BLOCKED':
      return step.blockedBy ? `Abre depois de: ${stepLabel[step.blockedBy]}` : 'Travada';
    case 'NOT_STARTED':
      return 'Ainda não começou';
    case 'IN_PROGRESS': {
      const who = step.waitingOn ? `Com ${partyLabel[step.waitingOn]}` : 'Em andamento';
      return step.total > 0 ? `${who} · ${step.resolved} de ${step.total}` : who;
    }
  }
}

/**
 * O botão único de próximo passo (DEC-RH-107). Quando é do RH, é botão; quando espera outra pessoa, é aviso.
 * `onAct` liga a ação na tela que usa (na fatia 1 só a página de detalhe, que rola até a área certa).
 */
export function NextActionBar({ next, firstName, onAct }: { next: NextAction | null; firstName: string; onAct?: (next: NextAction) => void }) {
  if (!next) return null;
  const text = nextActionText(next, firstName);
  if (isHrAction(next) && onAct) {
    return (
      <div className="flex flex-wrap items-center gap-3 rounded-field border border-brand/40 bg-brand-soft px-4 py-3">
        <span className="text-xs font-medium uppercase tracking-wide text-brand-light">Próximo passo</span>
        <Button onClick={() => onAct(next)}>
          {text} <ArrowRight className="size-4" />
        </Button>
      </div>
    );
  }
  return (
    <div className="flex flex-wrap items-center gap-3 rounded-field border border-border px-4 py-3 text-sm">
      <span className="text-xs font-medium uppercase tracking-wide text-muted">Próximo passo</span>
      <span>{text}</span>
    </div>
  );
}
