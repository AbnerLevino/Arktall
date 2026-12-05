// Tipos de página (DEC-RH-109, revisa o DEC-RH-74): cada tela de trabalho escolhe a moldura pelo que a pessoa faz nela,
// em vez de empilhar cards na mesma moldura. Cinco tipos:
//   Quadro        — acompanhar muitos (painel de Admissões, turma): largo, filtros em cima, lista ou matriz.
//   Caminho       — seguir uma pessoa do começo ao fim: etapas em cima, trabalho no meio, "quem deve" e "ao vivo" ao lado.
//   Tela de foco  — uma tarefa só, sem menu (conferência de documentos): ocupa a janela, sai com Esc.
//   Assistente    — criar algo em passos (nova admissão, turma): estreito, passos numerados, rodapé com avançar.
//   Configuração  — política da empresa (tipos usados, prazos, checklists): seções à esquerda, conteúdo à direita.

import { ArrowLeft, X } from 'lucide-react';
import { useEffect, useRef, type ReactNode } from 'react';
import { Link } from 'react-router';
import { cn } from '@/lib/cn';

interface Heading {
  title: ReactNode;
  description?: ReactNode;
  actions?: ReactNode;
}

function Header({ title, description, actions }: Heading) {
  return (
    <header className="mb-6 flex flex-wrap items-end justify-between gap-4">
      <div className="min-w-0">
        <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
        {description && <div className="mt-1 text-sm text-muted">{description}</div>}
      </div>
      {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
    </header>
  );
}

function Back({ to, label }: { to: string; label: string }) {
  return (
    <Link to={to} className="mb-6 inline-flex items-center gap-1 text-sm text-muted hover:text-text">
      <ArrowLeft className="size-4" aria-hidden="true" /> {label}
    </Link>
  );
}

/** Quadro: acompanhar muitos. `toolbar` = filtros e busca; o conteúdo é a lista, a matriz ou as estações. */
export function BoardPage({ toolbar, children, ...heading }: Heading & { toolbar?: ReactNode; children: ReactNode }) {
  return (
    <div className="mx-auto max-w-7xl">
      <Header {...heading} />
      {toolbar && <div className="mb-4 flex flex-wrap items-center gap-2">{toolbar}</div>}
      {children}
    </div>
  );
}

/**
 * Caminho: uma pessoa do começo ao fim. `steps` fica fixo em cima (as etapas numeradas), `next` logo abaixo (o
 * botão único de próximo passo) e `aside` à direita ("quem está devendo", "ao vivo"); no celular o lado desce.
 */
export function PathPage({
  back,
  steps,
  next,
  aside,
  children,
  ...heading
}: Heading & { back: { to: string; label: string }; steps: ReactNode; next?: ReactNode; aside?: ReactNode; children: ReactNode }) {
  return (
    <div className="mx-auto max-w-7xl">
      <Back {...back} />
      <Header {...heading} />
      <div className="mb-4">{steps}</div>
      {next && <div className="mb-6">{next}</div>}
      <div className={cn('grid gap-6', aside && 'lg:grid-cols-[minmax(0,1fr)_18rem]')}>
        <div className="min-w-0">{children}</div>
        {aside && <aside className="space-y-4">{aside}</aside>}
      </div>
    </div>
  );
}

/**
 * Tela de foco: uma tarefa só, cobrindo a janela inteira (sem barra de apps nem menu). Esc ou o X saem; o foco
 * entra na tela ao abrir para o teclado funcionar de cara (conferência por atalhos, DEC-RH-107).
 */
export function FocusPage({ title, meta, onExit, children }: { title: ReactNode; meta?: ReactNode; onExit: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => ref.current?.focus(), []);
  return (
    <div
      ref={ref}
      tabIndex={-1}
      role="dialog"
      aria-modal="true"
      aria-label={typeof title === 'string' ? title : undefined}
      onKeyDown={(e) => {
        if (e.key === 'Escape') onExit();
      }}
      className="fixed inset-0 z-50 flex flex-col bg-bg outline-none"
    >
      <header className="flex items-center gap-4 border-b border-border px-6 py-3">
        <h1 className="text-base font-semibold">{title}</h1>
        {meta && <div className="text-sm text-muted">{meta}</div>}
        <button type="button" onClick={onExit} className="ml-auto rounded-button p-2 text-muted hover:bg-elevated hover:text-text" aria-label="Sair da tela de foco (Esc)">
          <X className="size-5" />
        </button>
      </header>
      <div className="min-h-0 flex-1 overflow-auto">{children}</div>
    </div>
  );
}

/** Assistente: criar algo em passos. `steps` são os nomes; `current` é o índice; `footer` leva voltar e avançar. */
export function WizardPage({
  back,
  steps,
  current,
  footer,
  children,
  ...heading
}: Heading & { back: { to: string; label: string }; steps: string[]; current: number; footer: ReactNode; children: ReactNode }) {
  return (
    <div className="mx-auto max-w-3xl">
      <Back {...back} />
      <Header {...heading} />
      <ol className="mb-6 flex flex-wrap gap-2 text-sm">
        {steps.map((name, i) => (
          <li
            key={name}
            aria-current={i === current ? 'step' : undefined}
            className={cn(
              'inline-flex items-center gap-2 rounded-select px-3 py-1',
              i === current ? 'bg-brand-soft text-brand-light' : i < current ? 'text-text' : 'text-muted',
            )}
          >
            <span className="font-semibold">{i + 1}</span> {name}
          </li>
        ))}
      </ol>
      <div className="space-y-6">{children}</div>
      <footer className="mt-8 flex flex-wrap justify-between gap-2 border-t border-border pt-4">{footer}</footer>
    </div>
  );
}

/** Configuração: política da empresa. `sections` à esquerda (pílulas, DEC-RH-77), conteúdo da seção escolhida à direita. */
export function SettingsPage({
  sections,
  current,
  onSelect,
  children,
  ...heading
}: Heading & { sections: { id: string; label: string }[]; current: string; onSelect: (id: string) => void; children: ReactNode }) {
  return (
    <div className="mx-auto max-w-6xl">
      <Header {...heading} />
      <div className="grid gap-6 md:grid-cols-[14rem_minmax(0,1fr)]">
        <nav aria-label="Seções">
          <ul className="space-y-1">
            {sections.map((s) => (
              <li key={s.id}>
                <button
                  type="button"
                  onClick={() => onSelect(s.id)}
                  aria-current={s.id === current ? 'page' : undefined}
                  className={cn(
                    'w-full rounded-select px-3 py-1.5 text-left text-item',
                    s.id === current ? 'bg-select-active text-select-fg' : 'text-muted hover:bg-select-hover hover:text-text',
                  )}
                >
                  {s.label}
                </button>
              </li>
            ))}
          </ul>
        </nav>
        <div className="min-w-0">{children}</div>
      </div>
    </div>
  );
}
