import { Check, Copy, Loader2, Send } from 'lucide-react';
import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent } from '@/components/ui/dialog';
import { useReturnMessage } from './api';

// Devolução em lote (DEC-RH-91, DEC-RH-110): o RH marca enquanto confere e envia tudo de uma vez. A mensagem pronta
// (gerada pelo backend, a mesma que o e-mail pela conta da empresa vai usar) fica para copiar.

export function ReturnBatchBar({ count, busy, onSend }: { count: number; busy: boolean; onSend: () => void }) {
  return (
    <div role="region" aria-label="Devoluções marcadas" className="sticky bottom-4 z-10 mt-6 flex flex-wrap items-center justify-between gap-3 rounded-card border border-warning/40 bg-surface px-5 py-3 shadow-lg">
      <p className="text-sm">
        <span className="font-semibold">{count === 1 ? '1 item marcado' : `${count} itens marcados`}</span>
        <span className="text-muted"> para devolver. A pessoa só vê quando você enviar, tudo de uma vez.</span>
      </p>
      <Button onClick={onSend} disabled={busy}>
        {busy ? <Loader2 className="size-4 animate-spin" /> : <Send className="size-4" />} Enviar devoluções ({count})
      </Button>
    </div>
  );
}

export function ReturnMessageDialog({ open, onOpenChange, companyId, admissionId }: { open: boolean; onOpenChange: (o: boolean) => void; companyId: string; admissionId: string }) {
  const message = useReturnMessage(companyId, admissionId, open);
  const [copied, setCopied] = useState<'text' | 'html' | null>(null);
  const copy = async (kind: 'text' | 'html') => {
    if (!message.data) return;
    await navigator.clipboard?.writeText(kind === 'text' ? `${message.data.subject}\n\n${message.data.text}` : message.data.html).catch(() => undefined);
    setCopied(kind);
  };
  return (
    <Dialog open={open} onOpenChange={(o) => (onOpenChange(o), o || setCopied(null))}>
      <DialogContent title="Devoluções enviadas" description="A pessoa já vê no Arktall o que corrigir. Avise-a com a mensagem abaixo, pelo canal que preferir.">
        {message.isPending && <Loader2 className="size-5 animate-spin text-muted" />}
        {message.isError && <p className="text-sm text-warning">{message.error.message}</p>}
        {message.data && (
          <div className="space-y-3">
            <p className="text-sm">
              <span className="text-muted">Assunto: </span>
              <span data-testid="return-subject">{message.data.subject}</span>
            </p>
            {/* Prévia do e-mail: sandbox sem scripts; o HTML vem do servidor, só com texto escapado. */}
            <iframe title="Prévia do aviso" sandbox="" srcDoc={message.data.html} className="h-80 w-full rounded-field border border-border bg-white" />
            <p className="text-xs text-muted">Sem o motivo nem o documento: a pessoa vê os detalhes depois de entrar (DEC-RH-89). O envio automático pelo e-mail da empresa chega depois.</p>
            <div className="flex flex-wrap justify-end gap-2">
              <Button variant="outline" onClick={() => copy('html')}>
                {copied === 'html' ? <Check className="size-4" /> : <Copy className="size-4" />} Copiar HTML
              </Button>
              <Button onClick={() => copy('text')}>
                {copied === 'text' ? <Check className="size-4" /> : <Copy className="size-4" />} Copiar mensagem
              </Button>
            </div>
          </div>
        )}
      </DialogContent>
    </Dialog>
  );
}
