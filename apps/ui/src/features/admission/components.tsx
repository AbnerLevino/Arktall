import { Download, FileText, Loader2 } from 'lucide-react';
import { useState } from 'react';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/cn';
import { usePlatform } from '@/platform/PlatformProvider';
import { downloadFile } from './api';
import { itemStatusLabel, statusLabel } from './labels';
import { itemTone, statusTone } from './logic';
import type { AdmissionDocument, AdmissionStatus, ItemStatus } from './types';

export function StatusBadge({ status }: { status: AdmissionStatus }) {
  return <Badge tone={statusTone[status]}>{statusLabel[status]}</Badge>;
}

export function ItemStatusBadge({ status }: { status: ItemStatus }) {
  return <Badge tone={itemTone[status]}>{itemStatusLabel[status]}</Badge>;
}

/** Barra fina de progresso; `tone` muda a cor quando há algo pedindo atenção. */
export function ProgressBar({ done, total, tone = 'brand', className }: { done: number; total: number; tone?: 'brand' | 'ok' | 'warning'; className?: string }) {
  const pct = total === 0 ? 100 : Math.round((done / total) * 100);
  const color = { brand: 'bg-brand', ok: 'bg-ok', warning: 'bg-warning' }[tone];
  return (
    <div
      className={cn('h-1.5 w-full overflow-hidden rounded-full bg-border', className)}
      role="progressbar"
      aria-valuenow={done}
      aria-valuemin={0}
      aria-valuemax={total}
    >
      <div className={cn('h-full rounded-full transition-[width] duration-500', color)} style={{ width: `${pct}%` }} />
    </div>
  );
}

/** Link de download autorizado (o servidor audita cada leitura). */
export function DocumentLink({ companyId, doc }: { companyId: string; doc: AdmissionDocument }) {
  const platform = usePlatform();
  const [busy, setBusy] = useState(false);
  const label = doc.fileName ?? 'documento';
  return (
    <button
      type="button"
      onClick={async () => {
        setBusy(true);
        try {
          const { blob, fileName } = await downloadFile(companyId, doc.fileId);
          await platform.saveFile(fileName ?? label, blob);
        } finally {
          setBusy(false);
        }
      }}
      className={cn(
        'inline-flex max-w-full items-center gap-1.5 rounded-item px-1.5 py-0.5 text-xs hover:bg-elevated',
        doc.superseded ? 'text-muted line-through decoration-muted/60' : 'text-brand-light',
      )}
      title={doc.superseded ? 'Versão anterior, substituída' : doc.origin === 'GENERATED' ? 'Gerado pelo Arktall' : 'Enviado'}
    >
      {busy ? <Loader2 className="size-3.5 animate-spin" /> : doc.origin === 'GENERATED' ? <FileText className="size-3.5" /> : <Download className="size-3.5" />}
      <span className="truncate">{label}</span>
    </button>
  );
}
