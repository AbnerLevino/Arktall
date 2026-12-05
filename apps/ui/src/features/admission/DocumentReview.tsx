import { useQuery } from '@tanstack/react-query';
import { ChevronLeft, ChevronRight, FileQuestion, Loader2, ZoomIn, ZoomOut } from 'lucide-react';
import { useEffect, useState, type KeyboardEvent, type ReactNode } from 'react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/cn';
import { downloadFile, useAdmissionRecord } from './api';
import { DocumentLink, ItemStatusBadge } from './components';
import { ItemActions, itemSubtitle, type RowProps } from './ItemActions';
import { dateBR } from './labels';
import { canReview, currentDocument, isResolved, itemsIn } from './logic';
import type { AdmissionDetail, AdmissionDocument, AdmissionItem } from './types';

// Revisão em duas colunas do RH (DEC-RH-74) e o card Documentos: lista à esquerda, visualização à direita. O RH seleciona o documento, vê o arquivo
// dentro do card, confere com o dado da ficha que ele comprova e decide ali mesmo (Aprovar / ⋯). Ver o arquivo usa o
// download autorizado que já existia — no backend cada abertura fica na auditoria.

/** Escolha inicial: o primeiro esperando revisão com conteúdo; senão o primeiro com conteúdo; senão o primeiro. */
function initialSelection(items: AdmissionItem[], ready: (i: AdmissionItem) => boolean) {
  return items.find((i) => i.status === 'SUBMITTED' && ready(i))?.id ?? items.find(ready)?.id ?? items[0]?.id ?? null;
}

export type ReviewBlock = { title: string; items: AdmissionItem[] };

/**
 * Revisão em duas colunas (DEC-RH-74), usada por Documentos e pela Ficha: lista selecionável à esquerda; à direita o
 * conteúdo do item selecionado (`body`), com Aprovar/⋯ embaixo. Depois de aprovar, segue para o próximo esperando
 * revisão; as setas do teclado e ‹ › navegam.
 */
export function ReviewSplit({
  row,
  blocks: allBlocks,
  ready,
  body,
  footer,
  testId,
  height,
}: {
  row: RowProps;
  blocks: ReviewBlock[];
  ready: (i: AdmissionItem) => boolean;
  body: (item: AdmissionItem) => ReactNode;
  footer?: (item: AdmissionItem) => ReactNode;
  testId: string;
  /** Altura fixa do quadro em tela larga (classe Tailwind): não cresce nem encolhe ao trocar de item; rola por dentro. */
  height: string;
}) {
  const blocks = allBlocks.filter((b) => b.items.length > 0);
  const all = blocks.flatMap((b) => b.items);
  const [selectedId, setSelectedId] = useState<string | null>(() => initialSelection(all, ready));
  const selected = all.find((i) => i.id === selectedId) ?? null;
  const index = selected ? all.indexOf(selected) : -1;

  const go = (delta: number) => {
    const next = all[index + delta];
    if (next) setSelectedId(next.id);
  };
  // Depois de aprovar, segue para o próximo esperando revisão (primeiro os de baixo, depois os de cima).
  const afterApprove = () => {
    const pending = (i: AdmissionItem) => i.id !== selectedId && i.status === 'SUBMITTED' && !i.awaitingSignature;
    const next = all.slice(index + 1).find(pending) ?? all.slice(0, index).find(pending);
    if (next) setSelectedId(next.id);
  };
  const onKeyDown = (e: KeyboardEvent) => {
    if (e.target instanceof HTMLInputElement || e.target instanceof HTMLTextAreaElement) return;
    if (e.metaKey || e.ctrlKey || e.altKey) return;
    // Conferência pelo teclado (DEC-RH-91): A aprova e segue; D marca para devolver.
    const key = e.key.toLowerCase();
    if (selected && canReview(row.a.status) && !row.busy && (key === 'a' || key === 'd')) {
      if (key === 'a' && selected.status === 'SUBMITTED' && !selected.returnDraft && !selected.awaitingSignature) {
        e.preventDefault();
        row.onApprove(selected);
        afterApprove();
      } else if (key === 'd' && (selected.status === 'SUBMITTED' || selected.status === 'APPROVED') && !selected.returnDraft) {
        e.preventDefault();
        row.onAsk('return', selected);
      }
      return;
    }
    const delta = e.key === 'ArrowDown' || e.key === 'ArrowRight' ? 1 : e.key === 'ArrowUp' || e.key === 'ArrowLeft' ? -1 : 0;
    if (delta === 0) return;
    e.preventDefault();
    go(delta);
  };

  if (all.length === 0) return null;
  return (
    <div className={cn('grid gap-6 @3xl:grid-cols-[minmax(0,2fr)_minmax(0,3fr)]', height)} onKeyDown={onKeyDown}>
      <div className="min-h-0 space-y-6 overflow-y-auto pr-1">
        {blocks.map((b) => (
          <div key={b.title}>
            <div className="mb-2 flex items-baseline justify-between">
              <h3 className="text-sm font-semibold">{b.title}</h3>
              <span className="text-xs text-muted">
                {b.items.filter((x) => isResolved(x.status)).length}/{b.items.length} resolvidos
              </span>
            </div>
            <ul className="divide-y divide-border overflow-hidden rounded-field border border-border">
              {b.items.map((item) => {
                const active = item.id === selectedId;
                return (
                  <li key={item.id} data-testid={`item-${item.code}`}>
                    <button
                      type="button"
                      onClick={() => setSelectedId(item.id)}
                      aria-pressed={active}
                      className={cn(
                        'flex w-full items-center gap-3 px-4 py-3 text-left outline-none transition-colors focus-visible:bg-elevated',
                        active ? 'bg-select-active/60 shadow-[inset_3px_0_0] shadow-brand' : 'hover:bg-elevated/60',
                      )}
                    >
                      <span className="min-w-0 flex-1">
                        <span className="block truncate text-sm font-medium">
                          {item.label}
                          {!item.required && <span className="ml-2 text-xs font-normal text-muted">opcional</span>}
                        </span>
                        <span className="block truncate text-xs text-muted">{itemSubtitle(item)}</span>
                      </span>
                      {item.returnDraft ? (
                        <span className="shrink-0 rounded-full bg-warning-soft px-2 py-0.5 text-xs font-medium text-warning">Vai devolver</span>
                      ) : (
                        <ItemStatusBadge status={item.status} />
                      )}
                    </button>
                  </li>
                );
              })}
            </ul>
          </div>
        ))}
      </div>

      {selected ? (
        <section
          key={selected.id}
          data-testid={testId}
          aria-label={`Visualização: ${selected.label}`}
          className="flex min-h-0 min-w-0 flex-col rounded-field border border-border bg-bg/40 p-4"
        >
          <header className="mb-3 flex flex-wrap items-start justify-between gap-3">
            <div className="min-w-0">
              <div className="flex flex-wrap items-center gap-2">
                <h3 className="font-semibold">{selected.label}</h3>
                <ItemStatusBadge status={selected.status} />
              </div>
              <p className="text-xs text-muted">{itemSubtitle(selected)}</p>
            </div>
            <div className="flex items-center gap-1">
              <span className="mr-1 text-xs text-muted">
                {index + 1} de {all.length}
              </span>
              <Button size="sm" variant="ghost" onClick={() => go(-1)} disabled={index <= 0} aria-label="Item anterior">
                <ChevronLeft className="size-4" />
              </Button>
              <Button size="sm" variant="ghost" onClick={() => go(1)} disabled={index >= all.length - 1} aria-label="Próximo item">
                <ChevronRight className="size-4" />
              </Button>
            </div>
          </header>

          {/* Conteúdo rola por dentro; cabeçalho e rodapé (ações) ficam fixos no quadro. */}
          <div className="flex min-h-0 flex-1 flex-col overflow-y-auto">
            {body(selected)}
            {selected.returnDraft && (
              <p className="mt-3 rounded-field bg-warning-soft px-3 py-2 text-xs text-warning">Marcado para devolver: {selected.returnDraft} · sai no próximo envio de devoluções</p>
            )}
            {selected.status === 'RETURNED' && selected.returnComment && (
              <p className="mt-3 rounded-field bg-warning-soft px-3 py-2 text-xs text-warning">Devolvido: {selected.returnComment}</p>
            )}
            {selected.status === 'WAIVED' && selected.waiveReason && <p className="mt-3 text-xs text-muted">Dispensado: {selected.waiveReason}</p>}
          </div>

          <div className="mt-4 flex shrink-0 flex-wrap items-center justify-between gap-3 border-t border-border pt-3">
            <div className="flex min-w-0 flex-wrap items-center gap-1">{footer?.(selected)}</div>
            <div className="flex items-center gap-1.5">
              <ItemActions item={selected} row={row} onApproved={afterApprove} />
            </div>
          </div>
        </section>
      ) : (
        <p className="self-center text-center text-sm text-muted">Selecione um item para ver.</p>
      )}
    </div>
  );
}

/** Card Documentos: o arquivo, a conferência com a ficha e as versões. */
export function DocumentReview({ row }: { row: RowProps }) {
  const { a } = row;
  return (
    <ReviewSplit
      row={row}
      testId="doc-review"
      height="@3xl:h-[46rem]"
      blocks={[
        { title: 'Enviados pelo admitido', items: itemsIn(a, 'SENT') },
        { title: 'Gerados pelo RH', items: itemsIn(a, 'GENERATED') },
      ]}
      ready={(i) => currentDocument(i) !== null}
      body={(item) => {
        const doc = currentDocument(item);
        return (
          <>
            {doc ? (
              <FileView companyId={row.companyId} doc={doc} />
            ) : (
              <div className="flex min-h-72 flex-1 flex-col items-center justify-center gap-2 rounded-field border border-dashed border-border text-sm text-muted">
                <FileQuestion className="size-6" />
                {item.kind === 'GENERATED_DOCUMENT' ? 'Ainda não gerado: use "Gerar documentos" no topo.' : 'O admitido ainda não enviou este documento.'}
              </div>
            )}
            <Compare item={item} a={a} companyId={row.companyId} />
          </>
        );
      }}
      footer={(item) => {
        const doc = currentDocument(item);
        const older = item.documents.filter((d) => d.id !== doc?.id);
        return (
          <>
            {doc && <DocumentLink companyId={row.companyId} doc={doc} />}
            {older.length > 0 && <span className="text-xs text-muted">· versões anteriores:</span>}
            {older.map((d) => (
              <DocumentLink key={d.id} companyId={row.companyId} doc={d} />
            ))}
          </>
        );
      }}
    />
  );
}

/** O arquivo dentro do card: PDF no visualizador do navegador, imagem com zoom; outros tipos, só baixar. */
function FileView({ companyId, doc }: { companyId: string; doc: AdmissionDocument }) {
  const file = useQuery({ queryKey: ['file-view', companyId, doc.fileId], queryFn: () => downloadFile(companyId, doc.fileId), staleTime: Infinity });
  const [url, setUrl] = useState<string | null>(null);
  const [zoom, setZoom] = useState(false);
  const blob = file.data?.blob;

  useEffect(() => {
    if (!blob) return;
    const u = URL.createObjectURL(blob);
    setUrl(u);
    return () => URL.revokeObjectURL(u);
  }, [blob]);

  if (file.isError) return <p className="rounded-field border border-border p-6 text-sm text-muted">Não foi possível abrir o arquivo: {file.error.message}</p>;
  if (!url || !blob)
    return (
      <div className="flex min-h-72 flex-1 items-center justify-center rounded-field border border-border text-sm text-muted">
        <Loader2 className="mr-2 size-4 animate-spin" /> Abrindo o arquivo…
      </div>
    );

  const type = blob.type || doc.contentType || '';
  if (type === 'application/pdf')
    return <iframe title={doc.fileName ?? 'documento'} src={`${url}#view=FitH`} className="min-h-[28rem] w-full flex-1 rounded-field border border-border bg-white" />;
  if (type.startsWith('image/'))
    return (
      <div className="relative flex min-h-[28rem] flex-1 flex-col">
        <div className={cn('flex-1 rounded-field border border-border bg-shade/20', zoom ? 'overflow-auto' : 'flex items-center justify-center overflow-hidden')}>
          <img src={url} alt={doc.fileName ?? 'documento'} className={zoom ? 'max-w-none' : 'max-h-full max-w-full object-contain'} />
        </div>
        <Button size="sm" variant="outline" className="absolute right-2 top-2" onClick={() => setZoom(!zoom)} aria-label={zoom ? 'Ajustar à tela' : 'Ver em tamanho real'}>
          {zoom ? <ZoomOut className="size-4" /> : <ZoomIn className="size-4" />}
        </Button>
      </div>
    );
  return (
    <p className="rounded-field border border-border p-6 text-sm text-muted">
      Este tipo de arquivo não tem prévia no navegador. Baixe para conferir: <DocumentLink companyId={companyId} doc={doc} />
    </p>
  );
}

/** O dado da ficha que o documento comprova, ao lado do arquivo, para conferir sem trocar de tela. */
function Compare({ item, a, companyId }: { item: AdmissionItem; a: AdmissionDetail; companyId: string }) {
  const record = useAdmissionRecord(companyId, a.id, a.inviteAccepted);
  const p = record.data?.personal;
  if (!p) return null;
  const name: [string, string] = ['Nome', p.fullName ?? '—'];
  const cpf: [string, string] = ['CPF', p.cpf ?? '—'];
  const birth: [string, string] = ['Nascimento', dateBR(p.birthDate)];
  const cep = p.postalCode ? p.postalCode.replace(/^(\d{5})(\d{3})$/, '$1-$2') : '—';
  const byCode: Record<string, [string, string][]> = {
    ID_DOCUMENT: [name, cpf, birth],
    CPF_DOCUMENT: [name, cpf],
    PROOF_OF_ADDRESS: [name, ['Endereço', [p.street, p.number].filter(Boolean).join(', ') + (p.district ? ` — ${p.district}` : '')], ['Cidade', p.city ? `${p.city}/${p.state}` : '—'], ['CEP', cep]],
    CIVIL_CERTIFICATE: [name, birth],
    ENROLLMENT_PROOF: [name],
    CNPJ_CARD: [name],
    ASO: [name, ['Cargo', a.jobTitle ?? '—']],
  };
  const rows = byCode[item.code] ?? (item.kind === 'GENERATED_DOCUMENT' ? [name, cpf, ['Cargo', a.jobTitle ?? '—'], ['Início', dateBR(a.startDate)]] : [name]);
  return (
    <div className="mt-4 rounded-field border border-border px-4 py-3">
      <p className="mb-2 text-xs font-medium text-muted">Confira com a ficha</p>
      <dl className="grid gap-x-6 gap-y-1.5 text-sm @lg:grid-cols-2">
        {rows.map(([k, v]) => (
          <div key={k} className="flex min-w-0 gap-2">
            <dt className="shrink-0 text-muted">{k}</dt>
            <dd className="truncate">{v}</dd>
          </div>
        ))}
      </dl>
    </div>
  );
}
