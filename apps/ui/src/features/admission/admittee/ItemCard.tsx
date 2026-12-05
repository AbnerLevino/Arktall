import { Camera, Check, ChevronDown, CircleAlert, FileText, FolderOpen, Loader2, RefreshCw } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/cn';
import { DocumentLink, ItemStatusBadge } from '../components';
import { dateTimeBR } from '../labels';
import { admitteeCanTouch, currentDocument } from '../logic';
import type { AdmissionDetail, AdmissionItem, RecordView } from '../types';
import { RecordForm } from './forms';

export interface ItemActions {
  saveForm: (itemId: string, body: Record<string, unknown>) => void;
  upload: (itemId: string, file: File) => void;
  acknowledge: (itemId: string) => void;
  /** Aceite do documento gerado (fatia 5). */
  sign: (itemId: string) => void;
  pendingItemId: string | null;
  errorItemId: string | null;
  error: string | null;
  savedItemId: string | null;
}

/** Um item do checklist do admitido. Devolvido aparece em destaque com o comentário do RH (§5.2). */
export function ItemCard({
  item,
  admission,
  companyId,
  record,
  editable,
  actions,
}: {
  item: AdmissionItem;
  admission: AdmissionDetail;
  companyId: string;
  record: RecordView | undefined;
  editable: boolean;
  actions: ItemActions;
}) {
  const returned = item.status === 'RETURNED';
  const canAct = editable && admitteeCanTouch(item);
  const toSign = item.awaitingSignature;
  const [open, setOpen] = useState(returned || toSign || (canAct && item.status === 'PENDING' && item.kind === 'FORM_SECTION'));
  const busy = actions.pendingItemId === item.id;
  const error = actions.errorItemId === item.id ? actions.error : null;
  const done = !toSign && (item.status === 'APPROVED' || item.status === 'WAIVED' || item.status === 'SUBMITTED');
  const saved = actions.savedItemId === item.id;

  // Salvou, enviou ou deu ciência com sucesso: o item fecha sozinho (DEC-RH-74). Roda depois dos efeitos dos filhos,
  // então o formulário já limpou o rascunho local antes de sair da tela. Com erro, continua aberto.
  useEffect(() => {
    if (saved) setOpen(false);
  }, [saved]);

  return (
    <li
      data-testid={`item-${item.code}`}
      className={cn('transition-colors', returned && 'bg-warning-soft/40')}
    >
      <button type="button" onClick={() => setOpen(!open)} className="flex w-full items-center gap-3 px-4 py-3 text-left" aria-expanded={open}>
        <span
          className={cn(
            'flex size-6 shrink-0 items-center justify-center rounded-full border',
            done ? 'border-transparent bg-ok-soft text-ok' : returned ? 'border-transparent bg-warning-soft text-warning' : 'border-border',
          )}
        >
          {done ? <Check className="size-3.5" /> : returned ? <CircleAlert className="size-3.5" /> : null}
        </span>
        <span className="min-w-0 flex-1">
          <span className="block text-sm font-medium">
            {item.label}
            {!item.required && <span className="ml-1.5 text-xs font-normal text-muted">opcional</span>}
          </span>
          {returned && item.returnComment && <span className="block text-xs text-warning">O RH pediu: {item.returnComment}</span>}
        </span>
        {toSign ? (
          <span className="shrink-0 rounded-full bg-brand-soft px-2 py-0.5 text-xs font-medium text-brand-light">Para assinar</span>
        ) : (
          <ItemStatusBadge status={item.status} />
        )}
        <ChevronDown className={cn('size-4 shrink-0 text-muted transition-transform', open && 'rotate-180')} />
      </button>

      {open && (
        <div className="border-t border-border px-4 pb-4 pt-3">
          <p className="mb-3 text-xs leading-relaxed text-muted">{item.helpText}</p>
          {item.kind === 'FORM_SECTION' && item.formCode && (
            <RecordForm
              itemId={item.id}
              formCode={item.formCode}
              record={record}
              disabled={!canAct}
              busy={busy}
              error={error}
              saved={saved}
              onSave={(body) => actions.saveForm(item.id, body)}
            />
          )}
          {item.kind === 'FILE' && <FileItem item={item} companyId={companyId} canAct={canAct} busy={busy} error={error} onUpload={(f) => actions.upload(item.id, f)} />}
          {item.kind === 'ACKNOWLEDGEMENT' && (
            <AckItem item={item} admission={admission} companyId={companyId} canAct={canAct} busy={busy} error={error} onAck={() => actions.acknowledge(item.id)} />
          )}
          {item.kind === 'GENERATED_DOCUMENT' &&
            (currentDocument(item) ? (
              <div className="space-y-3">
                <div className="flex flex-wrap items-center gap-2 text-sm">
                  <span className="text-muted">Para você ler:</span>
                  <DocumentLink companyId={companyId} doc={currentDocument(item)!} />
                </div>
                {item.awaitingSignature ? (
                  <div className="flex flex-wrap items-center gap-3">
                    <Button disabled={busy} onClick={() => actions.sign(item.id)}>
                      {busy ? <Loader2 className="size-4 animate-spin" /> : <Check className="size-4" />} Li e aceito
                    </Button>
                    <span className="text-xs text-muted">Registramos a data, o endereço de rede e o navegador como prova do seu aceite.</span>
                  </div>
                ) : (
                  item.acknowledgedAt && <p className="text-sm text-ok">Aceito em {dateTimeBR(item.acknowledgedAt)}.</p>
                )}
                {error && <p className="text-sm text-warning">{error}</p>}
              </div>
            ) : (
              <p className="text-sm text-muted">O RH gera este documento a partir dos seus dados. Ele aparece aqui quando estiver pronto.</p>
            ))}
        </div>
      )}
    </li>
  );
}

/** Envio de arquivo: câmera do celular ou arquivo do computador, com prévia antes de enviar. */
function FileItem({ item, companyId, canAct, busy, error, onUpload }: { item: AdmissionItem; companyId: string; canAct: boolean; busy: boolean; error: string | null; onUpload: (f: File) => void }) {
  const camera = useRef<HTMLInputElement>(null);
  const picker = useRef<HTMLInputElement>(null);
  const [picked, setPicked] = useState<File | null>(null);
  const [preview, setPreview] = useState<string | null>(null);
  const current = currentDocument(item);

  useEffect(() => {
    // Prévia só do que o navegador renderiza (HEIC, por exemplo, não): os outros mostram nome e tamanho.
    if (!picked || !['image/jpeg', 'image/png'].includes(picked.type)) return setPreview(null);
    const url = URL.createObjectURL(picked);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [picked]);

  useEffect(() => {
    if (!busy && !error) setPicked(null);
  }, [busy, error, item.documents.length]);

  const choose = (e: React.ChangeEvent<HTMLInputElement>) => {
    const f = e.target.files?.[0];
    if (f) setPicked(f);
    e.target.value = '';
  };

  return (
    <div className="grid gap-3">
      {current && (
        <div className="flex flex-wrap items-center gap-2 text-sm">
          <span className="text-muted">Enviado:</span>
          <DocumentLink companyId={companyId} doc={current} />
          <span className="text-xs text-muted">{dateTimeBR(current.createdAt)}</span>
        </div>
      )}
      {canAct && !picked && (
        <div className="flex flex-wrap gap-2">
          <Button type="button" variant="outline" onClick={() => camera.current?.click()} className="sm:hidden">
            <Camera className="size-4" /> Tirar foto
          </Button>
          <Button type="button" variant="outline" onClick={() => picker.current?.click()}>
            {current ? <RefreshCw className="size-4" /> : <FolderOpen className="size-4" />} {current ? 'Enviar outro' : 'Escolher arquivo'}
          </Button>
          <input ref={camera} type="file" accept="image/*" capture="environment" hidden onChange={choose} />
          <input ref={picker} type="file" accept="application/pdf,image/jpeg,image/png" hidden onChange={choose} data-testid={`file-${item.code}`} />
          <span className="self-center text-xs text-muted">PDF, JPEG ou PNG até 10 MB</span>
        </div>
      )}
      {picked && (
        <div className="grid gap-3 rounded-field border border-border p-3">
          {preview ? (
            <img src={preview} alt="Prévia do arquivo" className="max-h-56 w-full rounded-item object-contain" />
          ) : (
            <p className="flex items-center gap-2 text-sm">
              <FileText className="size-4 text-muted" /> {picked.name}
              <span className="text-xs text-muted">{(picked.size / 1024).toFixed(0)} KB</span>
            </p>
          )}
          <div className="flex gap-2">
            <Button type="button" onClick={() => onUpload(picked)} disabled={busy}>
              {busy && <Loader2 className="size-4 animate-spin" />} Enviar
            </Button>
            <Button type="button" variant="ghost" onClick={() => setPicked(null)} disabled={busy}>
              Trocar
            </Button>
          </div>
        </div>
      )}
      {error && (
        <p className="text-sm text-warning" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}

function AckItem({ item, admission, companyId, canAct, busy, error, onAck }: { item: AdmissionItem; admission: AdmissionDetail; companyId: string; canAct: boolean; busy: boolean; error: string | null; onAck: () => void }) {
  const doc = currentDocument(item);
  const needsDoc = item.code === 'EQUIPMENT_TERM';
  return (
    <div className="grid gap-3">
      {item.code === 'FIRST_DAY' && admission.firstDayNotes && (
        <p className="rounded-field border border-border bg-surface p-3 text-sm">{admission.firstDayNotes}</p>
      )}
      {doc && (
        <div className="flex flex-wrap items-center gap-2 text-sm">
          <span className="text-muted">Leia antes:</span>
          <DocumentLink companyId={companyId} doc={doc} />
        </div>
      )}
      {item.acknowledgedAt ? (
        <p className="text-sm text-ok">Ciência registrada em {dateTimeBR(item.acknowledgedAt)}.</p>
      ) : needsDoc && !doc ? (
        <p className="text-sm text-muted">Se você receber equipamento, o RH gera o termo e ele aparece aqui.</p>
      ) : (
        canAct && (
          <Button type="button" onClick={onAck} disabled={busy} className="justify-self-start">
            {busy ? <Loader2 className="size-4 animate-spin" /> : <Check className="size-4" />} Li e estou de acordo
          </Button>
        )
      )}
      {error && (
        <p className="text-sm text-warning" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
