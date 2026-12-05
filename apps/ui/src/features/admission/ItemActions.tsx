import { Ban, Check, MoreHorizontal, RotateCcw, Undo2, Upload } from 'lucide-react';
import { useRef } from 'react';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import { dateTimeBR } from './labels';
import { canGenerate, canReview, currentDocument } from './logic';
import type { AdmissionDetail, AdmissionItem } from './types';

/** O que a tela de detalhe passa para cada item revisável (linhas da ficha e painel de documentos). */
export type RowProps = {
  a: AdmissionDetail;
  companyId: string;
  busy: boolean;
  onApprove: (item: AdmissionItem) => void;
  onAsk: (kind: 'return' | 'waive', item: AdmissionItem) => void;
  onRegenerate: (item: AdmissionItem) => void;
  onUploadSigned: (item: AdmissionItem, file: File) => void;
  /** Tira a marcação de devolver (DEC-RH-91). */
  onUnmark: (item: AdmissionItem) => void;
};

/** Linha de apoio do item: quem fez o quê e quando. */
export function itemSubtitle(item: AdmissionItem): string {
  if (item.returnDraft) return `Vai devolver: ${item.returnDraft}`;
  if (item.awaitingSignature) return 'Gerado · aguardando o aceite da pessoa';
  if (item.submittedBy === 'HR' && item.submittedAt) return `Anexado pelo RH em ${dateTimeBR(item.submittedAt)}`;
  if (item.kind === 'GENERATED_DOCUMENT') return currentDocument(item) ? 'Gerado pelo Arktall' : 'O RH gera a partir dos dados';
  if (item.kind === 'ACKNOWLEDGEMENT') return item.acknowledgedAt ? `Ciência em ${dateTimeBR(item.acknowledgedAt)}` : 'Aguardando ciência';
  return item.submittedAt ? `Enviado em ${dateTimeBR(item.submittedAt)}` : 'Aguardando o admitido';
}

/**
 * Ações de revisão de um item (atalhos na conferência: A aprova, D marca para devolver): só Aprovar fica à vista; Devolver, Dispensar e as ações de documento gerado ficam no
 * menu "⋯" (DEC-RH-74). modal={false}: o menu abre um Dialog (devolver/dispensar) e o modo modal do Radix travaria o
 * foco da página.
 */
export function ItemActions({ item, row, onApproved }: { item: AdmissionItem; row: RowProps; onApproved?: () => void }) {
  const fileInput = useRef<HTMLInputElement>(null);
  const { a, busy } = row;
  const review = canReview(a.status);
  const showApprove = review && item.status === 'SUBMITTED' && !item.returnDraft && !item.awaitingSignature;
  const showReturn = review && (item.status === 'SUBMITTED' || item.status === 'APPROVED') && !item.returnDraft;
  const showUnmark = review && !!item.returnDraft;
  // Documento que chegou por fora entra no item (DEC-RH-102).
  const showAttach = item.kind === 'FILE' && a.inviteAccepted && canGenerate(a.status) && item.status !== 'APPROVED' && item.status !== 'WAIVED';
  const showWaive = review && ['PENDING', 'SUBMITTED', 'RETURNED'].includes(item.status);
  const showGenerated =
    item.kind === 'GENERATED_DOCUMENT' && currentDocument(item) !== null && canGenerate(a.status) && item.status !== 'APPROVED' && item.status !== 'WAIVED';
  const hasMenu = showGenerated || showWaive || showReturn || showUnmark || showAttach;
  if (!showApprove && !hasMenu) return null;
  return (
    <>
      {showApprove && (
        <Button
          size="sm"
          variant="outline"
          onClick={() => {
            row.onApprove(item);
            onApproved?.();
          }}
          disabled={busy}
          aria-label={`Aprovar ${item.label}`}
        >
          <Check className="size-3.5" /> Aprovar
        </Button>
      )}
      {hasMenu && (
        <DropdownMenu modal={false}>
          <DropdownMenuTrigger asChild>
            <Button size="sm" variant="ghost" disabled={busy} aria-label={`Mais ações: ${item.label}`}>
              <MoreHorizontal className="size-4" />
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end">
            {showReturn && (
              <DropdownMenuItem onSelect={() => row.onAsk('return', item)}>
                <Undo2 className="size-3.5" /> Marcar para devolver
              </DropdownMenuItem>
            )}
            {showUnmark && (
              <DropdownMenuItem onSelect={() => row.onUnmark(item)}>
                <Undo2 className="size-3.5" /> Desmarcar devolução
              </DropdownMenuItem>
            )}
            {showAttach && (
              <DropdownMenuItem onSelect={() => fileInput.current?.click()}>
                <Upload className="size-3.5" /> Anexar arquivo recebido
              </DropdownMenuItem>
            )}
            {showWaive && (
              <DropdownMenuItem onSelect={() => row.onAsk('waive', item)}>
                <Ban className="size-3.5" /> Dispensar
              </DropdownMenuItem>
            )}
            {showGenerated && (
              <>
                <DropdownMenuItem onSelect={() => row.onRegenerate(item)}>
                  <RotateCcw className="size-3.5" /> Gerar de novo
                </DropdownMenuItem>
                <DropdownMenuItem onSelect={() => fileInput.current?.click()}>
                  <Upload className="size-3.5" /> Anexar assinado
                </DropdownMenuItem>
              </>
            )}
          </DropdownMenuContent>
        </DropdownMenu>
      )}
      {(showGenerated || showAttach) && (
        <input
          ref={fileInput}
          type="file"
          accept="application/pdf,image/jpeg,image/png"
          hidden
          onChange={(e) => {
            const f = e.target.files?.[0];
            if (f) row.onUploadSigned(item, f);
            e.target.value = '';
          }}
        />
      )}
    </>
  );
}
