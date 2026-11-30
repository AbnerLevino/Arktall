import {
  ArrowLeft,
  Ban,
  Check,
  CircleAlert,
  Eye,
  FilePlus2,
  Link2,
  Loader2,
  PackageCheck,
  RotateCcw,
  Undo2,
  Upload,
  UserCheck,
} from 'lucide-react';
import { useRef, useState, type ReactNode } from 'react';
import { Link, useParams } from 'react-router';
import { apiGet } from '@/api/client';
import { useDepartments } from '@/api/queries';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Dialog, DialogContent } from '@/components/ui/dialog';
import { Field, Input, Textarea } from '@/components/ui/field';
import { cn } from '@/lib/cn';
import { usePlatform } from '@/platform/PlatformProvider';
import { roleLabel, useCompanyWorkspace } from '@/shell/workspace';
import { useAdmission, useAdmissionActions, useAdmissionRecord } from './api';
import { DocumentLink, ItemStatusBadge, ProgressBar, StatusBadge } from './components';
import { dateBR, dateTimeBR, employmentTypeLabel, money, sectionLabel, timelineLabel } from './labels';
import { blockingConclusion, canConclude, canExport, canGenerate, canReview, currentDocument, isTerminal } from './logic';
import type { AdmissionDetail, AdmissionItem, RecordView } from './types';

type Ask = { kind: 'return' | 'waive'; item: AdmissionItem } | { kind: 'cancel' | 'reopen' } | null;

/** RH › Admissões › detalhe (ADMISSAO-TECNICO §5.1): seções com itens, revisão item a item, documentos e linha do tempo. */
export function AdmissionDetailPage() {
  const { company } = useCompanyWorkspace();
  const { admissionId = '' } = useParams();
  const admission = useAdmission(company.companyId, admissionId);
  const actions = useAdmissionActions(company.companyId, admissionId);
  const [ask, setAsk] = useState<Ask>(null);
  const [generateOpen, setGenerateOpen] = useState(false);
  const [exportOpen, setExportOpen] = useState(false);
  const [link, setLink] = useState<string | null>(null);

  if (admission.isPending) return <Loader2 className="size-5 animate-spin text-muted" />;
  if (admission.isError) return <p className="text-sm text-muted">{admission.error.message}</p>;
  const a = admission.data;
  const blocking = blockingConclusion(a);
  const busy = Object.values(actions).some((m) => m.isPending);
  const lastError = Object.values(actions).find((m) => m.error)?.error?.message;

  return (
    <div>
      <Link to={`/c/${company.companyId}/rh/admissoes`} className="mb-4 inline-flex items-center gap-1 text-sm text-muted hover:text-text">
        <ArrowLeft className="size-4" /> Admissões
      </Link>

      <header className="mb-6 flex flex-wrap items-start justify-between gap-4">
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="text-2xl font-semibold tracking-tight">{a.inviteeName}</h1>
            <StatusBadge status={a.status} />
          </div>
          <p className="mt-1 text-sm text-muted">
            {a.jobTitle ?? 'Sem cargo'} · {employmentTypeLabel[a.employmentType]} · começa em {dateBR(a.startDate)}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {canGenerate(a.status) && a.inviteAccepted && (
            <Button variant="outline" onClick={() => setGenerateOpen(true)} disabled={busy}>
              <FilePlus2 className="size-4" /> Gerar documentos
            </Button>
          )}
          {a.status === 'WITH_ACCOUNTANT' && (
            <Button variant="outline" onClick={() => setAsk({ kind: 'reopen' })} disabled={busy}>
              <RotateCcw className="size-4" /> Reabrir revisão
            </Button>
          )}
          {canExport(a.status) && (
            <Button variant="outline" onClick={() => setExportOpen(true)} disabled={busy || blocking.length > 0}>
              <PackageCheck className="size-4" /> {a.status === 'WITH_ACCOUNTANT' ? 'Baixar pacote' : 'Enviar ao contador'}
            </Button>
          )}
          {canConclude(a.status) && (
            <Button onClick={() => actions.conclude.mutate()} disabled={busy || blocking.length > 0}>
              {actions.conclude.isPending ? <Loader2 className="size-4 animate-spin" /> : <UserCheck className="size-4" />} Concluir admissão
            </Button>
          )}
        </div>
      </header>

      {lastError && (
        <p className="mb-4 flex items-start gap-2 rounded-field border border-warning/30 bg-warning-soft px-3 py-2 text-sm text-warning" role="alert">
          <CircleAlert className="mt-0.5 size-4 shrink-0" /> {lastError}
        </p>
      )}

      <InviteBanner a={a} onReissue={() => actions.reissueInvite.mutate(undefined, { onSuccess: (r) => setLink(r.inviteLink) })} link={link} busy={busy} />

      {a.status === 'CONCLUDED' && (
        <Card className="mb-6 flex items-center gap-3 border-ok/30 p-4 text-sm">
          <Check className="size-5 text-ok" />
          {a.inviteeName.split(' ')[0]} agora é colaborador(a) da empresa, com o contrato registrado. Os acessos do primeiro dia saem a partir daqui.
        </Card>
      )}
      {a.status === 'CANCELLED' && (
        <Card className="mb-6 p-4 text-sm text-muted">Admissão cancelada: {a.cancelReason}</Card>
      )}

      <div className="space-y-4">
          <Card className="p-5">
            <div className="mb-2 flex items-baseline justify-between text-sm">
              <span className="font-medium">
                {a.progress.resolved} de {a.progress.total} obrigatórios resolvidos
              </span>
              {a.progress.awaitingReview > 0 && <span className="text-xs text-brand-light">{a.progress.awaitingReview} esperando sua revisão</span>}
            </div>
            <ProgressBar done={a.progress.resolved} total={a.progress.total} tone={a.status === 'CONCLUDED' ? 'ok' : 'brand'} />
            {!isTerminal(a.status) && blocking.length > 0 && (
              <p className="mt-2 text-xs text-muted">
                {blocking.length} {blocking.length === 1 ? 'item obrigatório falta' : 'itens obrigatórios faltam'} para enviar ao contador e concluir.
              </p>
            )}
          </Card>

          <div className="grid gap-4 sm:grid-cols-2">
            <Terms a={a} companyId={company.companyId} />
            {a.inviteAccepted ? <RecordCard companyId={company.companyId} admissionId={a.id} /> : null}
          </div>

          {a.sections.map((s) => (
            <Card key={s.section} className="overflow-hidden">
              <div className="flex items-baseline justify-between border-b border-border px-5 py-3">
                <h2 className="font-semibold">{sectionLabel[s.section].title}</h2>
                <span className="text-xs text-muted">
                  {s.items.filter((i) => i.status === 'APPROVED' || i.status === 'WAIVED').length}/{s.items.length}
                </span>
              </div>
              <ul className="divide-y divide-border">
                {s.items.map((item) => (
                  <ItemRow
                    key={item.id}
                    item={item}
                    a={a}
                    companyId={company.companyId}
                    busy={busy}
                    onApprove={() => actions.approve.mutate(item.id)}
                    onAsk={(kind) => setAsk({ kind, item })}
                    onRegenerate={() => actions.generate.mutate({ itemIds: [item.id] })}
                    onUploadSigned={(file) => actions.uploadSigned.mutate({ itemId: item.id, file })}
                  />
                ))}
              </ul>
            </Card>
          ))}

          <Timeline a={a} />

          {!isTerminal(a.status) && (
            <button onClick={() => setAsk({ kind: 'cancel' })} className="inline-flex items-center gap-1.5 text-sm text-muted hover:text-warning">
              <Ban className="size-4" /> Cancelar admissão
            </button>
          )}
        </div>


      <TextDialog
        open={ask !== null}
        onOpenChange={(o) => !o && setAsk(null)}
        ask={ask}
        busy={busy}
        onConfirm={(text) => {
          const done = { onSuccess: () => setAsk(null) };
          if (!ask) return;
          if (ask.kind === 'return') actions.returnItem.mutate({ itemId: ask.item.id, text }, done);
          if (ask.kind === 'waive') actions.waive.mutate({ itemId: ask.item.id, text }, done);
          if (ask.kind === 'cancel') actions.cancel.mutate(text, done);
          if (ask.kind === 'reopen') actions.reopen.mutate(text, done);
        }}
      />
      <GenerateDialog open={generateOpen} onOpenChange={setGenerateOpen} busy={actions.generate.isPending} onConfirm={(equipmentDescription) => actions.generate.mutate({ equipmentDescription: equipmentDescription || undefined }, { onSuccess: () => setGenerateOpen(false) })} />
      <ExportDialog
        open={exportOpen}
        onOpenChange={setExportOpen}
        busy={actions.exportPackage.isPending}
        exportPackage={(sensitive) => actions.exportPackage.mutateAsync(sensitive)}
      />
    </div>
  );
}

function InviteBanner({ a, onReissue, link, busy }: { a: AdmissionDetail; onReissue: () => void; link: string | null; busy: boolean }) {
  if (a.inviteAccepted || isTerminal(a.status) || !a.invite) return null;
  const expired = a.invite.state !== 'VALID';
  return (
    <Card className={cn('mb-6 p-4', expired && 'border-warning/30')}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="flex items-center gap-2 text-sm">
          <Link2 className="size-4 text-muted" />
          {expired
            ? 'O link do convite não vale mais.'
            : `Convite enviado — ${a.inviteeName.split(' ')[0]} ainda não abriu. O link vale até ${dateBR(a.invite.expiresAt)}.`}
        </p>
        <Button size="sm" variant="outline" onClick={onReissue} disabled={busy}>
          Gerar novo link
        </Button>
      </div>
      {link && (
        <p className="mt-3 rounded-field border border-border bg-bg px-3 py-2 text-xs">
          <span className="text-muted">Novo link (o anterior deixou de valer): </span>
          <code data-testid="invite-link" className="break-all">
            {link}
          </code>
        </p>
      )}
    </Card>
  );
}

function ItemRow({
  item,
  a,
  companyId,
  busy,
  onApprove,
  onAsk,
  onRegenerate,
  onUploadSigned,
}: {
  item: AdmissionItem;
  a: AdmissionDetail;
  companyId: string;
  busy: boolean;
  onApprove: () => void;
  onAsk: (kind: 'return' | 'waive') => void;
  onRegenerate: () => void;
  onUploadSigned: (file: File) => void;
}) {
  const fileInput = useRef<HTMLInputElement>(null);
  const review = canReview(a.status);
  const generated = item.kind === 'GENERATED_DOCUMENT';
  const hasDoc = currentDocument(item) !== null;
  const showApprove = review && item.status === 'SUBMITTED';
  const showReturn = review && (item.status === 'SUBMITTED' || item.status === 'APPROVED');
  const showWaive = review && ['PENDING', 'SUBMITTED', 'RETURNED'].includes(item.status);
  const showGenerated = generated && hasDoc && canGenerate(a.status) && item.status !== 'APPROVED' && item.status !== 'WAIVED';
  return (
    <li className="px-5 py-3.5" data-testid={`item-${item.code}`}>
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-sm font-medium">
            {item.label}
            {!item.required && <span className="ml-2 text-xs font-normal text-muted">opcional</span>}
          </p>
          <p className="text-xs text-muted">
            {generated
              ? hasDoc
                ? 'Gerado pelo Arktall'
                : 'O RH gera a partir dos dados'
              : item.kind === 'ACKNOWLEDGEMENT'
                ? item.acknowledgedAt
                  ? `Ciência em ${dateTimeBR(item.acknowledgedAt)}`
                  : 'Aguardando ciência'
                : item.submittedAt
                  ? `Enviado em ${dateTimeBR(item.submittedAt)}`
                  : 'Aguardando o admitido'}
          </p>
        </div>
        <ItemStatusBadge status={item.status} />
      </div>
      {item.documents.length > 0 && (
        <div className="mt-1.5 flex flex-wrap gap-1">
          {item.documents.map((d) => (
            <DocumentLink key={d.id} companyId={companyId} doc={d} />
          ))}
        </div>
      )}
      {item.status === 'RETURNED' && item.returnComment && (
        <p className="mt-2 rounded-field bg-warning-soft px-2.5 py-1.5 text-xs text-warning">Devolvido: {item.returnComment}</p>
      )}
      {item.status === 'WAIVED' && item.waiveReason && <p className="mt-1 text-xs text-muted">Dispensado: {item.waiveReason}</p>}
      {(showApprove || showReturn || showWaive || showGenerated) && (
        <div className="mt-2.5 flex flex-wrap justify-end gap-1.5">
          {showGenerated && (
            <>
              <Button size="sm" variant="ghost" onClick={onRegenerate} disabled={busy} title="Gera de novo com os dados atuais; o anterior fica guardado">
                <RotateCcw className="size-3.5" /> Gerar de novo
              </Button>
              <Button size="sm" variant="ghost" onClick={() => fileInput.current?.click()} disabled={busy} title="Contrato assinado fora do sistema">
                <Upload className="size-3.5" /> Anexar assinado
              </Button>
              <input
                ref={fileInput}
                type="file"
                accept="application/pdf,image/jpeg,image/png"
                hidden
                onChange={(e) => {
                  const f = e.target.files?.[0];
                  if (f) onUploadSigned(f);
                  e.target.value = '';
                }}
              />
            </>
          )}
          {showWaive && (
            <Button size="sm" variant="ghost" onClick={() => onAsk('waive')} disabled={busy} aria-label={`Dispensar ${item.label}`}>
              Dispensar
            </Button>
          )}
          {showReturn && (
            <Button size="sm" variant="ghost" onClick={() => onAsk('return')} disabled={busy} aria-label={`Devolver ${item.label}`}>
              <Undo2 className="size-3.5" /> Devolver
            </Button>
          )}
          {showApprove && (
            <Button size="sm" variant="outline" onClick={onApprove} disabled={busy} aria-label={`Aprovar ${item.label}`}>
              <Check className="size-3.5" /> Aprovar
            </Button>
          )}
        </div>
      )}
    </li>
  );
}

function Terms({ a, companyId }: { a: AdmissionDetail; companyId: string }) {
  const departments = useDepartments(companyId);
  const dept = departments.data?.find((d) => d.id === a.departmentId)?.name;
  const rows: [string, ReactNode][] = [
    ['E-mail', a.inviteeEmail ?? '—'],
    ['Papel', roleLabel[a.role]],
    ['Contrato', employmentTypeLabel[a.employmentType]],
    [a.employmentType === 'CONTRACTOR' ? 'Valor' : 'Salário', money(a.employmentType === 'CONTRACTOR' ? a.contractValue : a.salaryAmount)],
    ['Jornada', a.weeklyHours ? `${a.weeklyHours} h/semana` : '—'],
    ['Período', `${dateBR(a.startDate)}${a.endDate ? ` a ${dateBR(a.endDate)}` : ''}`],
    ['Departamento', dept ?? '—'],
  ];
  return (
    <Card className="p-5">
      <h2 className="mb-3 text-sm font-semibold">Termos propostos</h2>
      <dl className="space-y-2 text-sm">
        {rows.map(([k, v]) => (
          <div key={k} className="flex justify-between gap-3">
            <dt className="text-muted">{k}</dt>
            <dd className="truncate text-right">{v}</dd>
          </div>
        ))}
      </dl>
    </Card>
  );
}

/** Ficha mascarada; dados completos e sensíveis só por leitura auditada (VIEW_SENSITIVE). */
function RecordCard({ companyId, admissionId }: { companyId: string; admissionId: string }) {
  const record = useAdmissionRecord(companyId, admissionId, true);
  const [full, setFull] = useState<RecordView | null>(null);
  const [open, setOpen] = useState(false);
  const p = record.data?.personal;
  return (
    <Card className="p-5">
      <h2 className="mb-3 text-sm font-semibold">Ficha</h2>
      {!p ? (
        <p className="text-sm text-muted">Ainda não preenchida.</p>
      ) : (
        <dl className="space-y-2 text-sm">
          <div className="flex justify-between gap-3">
            <dt className="text-muted">Nome</dt>
            <dd className="truncate">{p.fullName}</dd>
          </div>
          <div className="flex justify-between gap-3">
            <dt className="text-muted">CPF</dt>
            <dd>{p.cpf}</dd>
          </div>
          <div className="flex justify-between gap-3">
            <dt className="text-muted">Cidade</dt>
            <dd className="truncate">{p.city ? `${p.city}/${p.state}` : '—'}</dd>
          </div>
          {record.data?.bankAccount && (
            <div className="flex justify-between gap-3">
              <dt className="text-muted">Conta</dt>
              <dd>
                {record.data.bankAccount.bankCode} · {record.data.bankAccount.accountNumber}
              </dd>
            </div>
          )}
        </dl>
      )}
      <Dialog open={open} onOpenChange={setOpen}>
        <Button
          size="sm"
          variant="ghost"
          className="mt-3 -ml-2"
          onClick={async () => {
            setFull(await apiGet<RecordView>(`/api/companies/${companyId}/admissions/${admissionId}/record/sensitive`));
            setOpen(true);
          }}
        >
          <Eye className="size-3.5" /> Ver dados completos
        </Button>
        <DialogContent title="Dados completos" description="Esta consulta fica registrada na auditoria. Inclui dados sensíveis (LGPD art. 5º, II).">
          {full && (
            <dl className="grid grid-cols-[9rem_1fr] gap-x-4 gap-y-1.5 text-sm">
              {Object.entries(full.personal ?? {})
                .filter(([, v]) => v)
                .map(([k, v]) => (
                  <div key={k} className="contents">
                    <dt className="text-muted">{k}</dt>
                    <dd className="break-all">{v}</dd>
                  </div>
                ))}
              {full.sensitive && (
                <>
                  <dt className="text-muted">Raça/cor</dt>
                  <dd>{full.sensitive.raceColor}</dd>
                  <dt className="text-muted">Deficiência</dt>
                  <dd>{full.sensitive.hasDisability ? (full.sensitive.disabilityType ?? 'sim') : 'não'}</dd>
                </>
              )}
            </dl>
          )}
        </DialogContent>
      </Dialog>
    </Card>
  );
}

function Timeline({ a }: { a: AdmissionDetail }) {
  if (a.timeline.length === 0) return null;
  return (
    <Card className="p-5">
      <h2 className="mb-3 text-sm font-semibold">Linha do tempo</h2>
      <ol className="space-y-3 border-l border-border pl-4">
        {[...a.timeline].reverse().map((e, i) => (
          <li key={i} className="relative text-sm">
            <span className="absolute -left-[1.3rem] top-1.5 size-2 rounded-full bg-border-active" />
            <p>{timelineLabel[e.action] ?? e.action}</p>
            <p className="text-xs text-muted">
              {dateTimeBR(e.at)}
              {e.actorName && ` · ${e.actorName}`}
            </p>
          </li>
        ))}
      </ol>
    </Card>
  );
}

const ASK_TEXT = {
  return: { title: 'Devolver item', label: 'O que precisa ser corrigido?', confirm: 'Devolver', hint: 'A pessoa vê este comentário no item.' },
  waive: { title: 'Dispensar item', label: 'Motivo da dispensa', confirm: 'Dispensar', hint: 'Fica registrado na auditoria.' },
  cancel: { title: 'Cancelar admissão', label: 'Motivo do cancelamento', confirm: 'Cancelar admissão', hint: 'O convite deixa de valer e os documentos passam à retenção de fim da finalidade.' },
  reopen: { title: 'Reabrir revisão', label: 'O que o contador apontou? (opcional)', confirm: 'Reabrir', hint: undefined },
};

function TextDialog({ open, onOpenChange, ask, busy, onConfirm }: { open: boolean; onOpenChange: (o: boolean) => void; ask: Ask; busy: boolean; onConfirm: (text: string) => void }) {
  const [text, setText] = useState('');
  if (!ask) return null;
  const t = ASK_TEXT[ask.kind];
  const optional = ask.kind === 'reopen';
  return (
    <Dialog open={open} onOpenChange={(o) => { onOpenChange(o); if (!o) setText(''); }}>
      <DialogContent title={t.title} description={'item' in ask ? ask.item.label : undefined}>
        <Field label={t.label} hint={t.hint}>
          <Textarea value={text} onChange={(e) => setText(e.target.value)} autoFocus />
        </Field>
        <div className="mt-5 flex justify-end">
          <Button disabled={busy || (!optional && !text.trim())} onClick={() => onConfirm(text.trim())}>
            {busy && <Loader2 className="size-4 animate-spin" />} {t.confirm}
          </Button>
        </div>
      </DialogContent>
    </Dialog>
  );
}

function GenerateDialog({ open, onOpenChange, busy, onConfirm }: { open: boolean; onOpenChange: (o: boolean) => void; busy: boolean; onConfirm: (equipment: string) => void }) {
  const [equipment, setEquipment] = useState('');
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent title="Gerar documentos" description="Contrato, ficha de registro e termos saem dos dados preenchidos, com a versão do modelo guardada.">
        <Field label="Equipamento entregue (opcional)" hint="Preencha para gerar também o termo de responsabilidade de equipamento.">
          <Input value={equipment} onChange={(e) => setEquipment(e.target.value)} placeholder="Ex.: Notebook Dell Latitude 5440, nº de série…" />
        </Field>
        <p className="mt-3 text-xs text-muted">Os modelos atuais são de demonstração: o texto jurídico precisa de revisão antes do uso real.</p>
        <div className="mt-5 flex justify-end">
          <Button disabled={busy} onClick={() => onConfirm(equipment.trim())}>
            {busy && <Loader2 className="size-4 animate-spin" />} Gerar
          </Button>
        </div>
      </DialogContent>
    </Dialog>
  );
}

function ExportDialog({ open, onOpenChange, busy, exportPackage }: { open: boolean; onOpenChange: (o: boolean) => void; busy: boolean; exportPackage: (sensitive: boolean) => Promise<{ blob: Blob; fileName: string | null }> }) {
  const platform = usePlatform();
  const [sensitive, setSensitive] = useState(false);
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent size="sm" title="Pacote para o contador" description="ZIP com os documentos aprovados e a ficha em planilha.">
        <label className="flex items-start gap-2 text-sm">
          <input type="checkbox" className="mt-1" checked={sensitive} onChange={(e) => setSensitive(e.target.checked)} />
          <span>
            Incluir raça/cor e deficiência
            <span className="block text-xs text-muted">Dados sensíveis: só se o contador precisar (eSocial). A inclusão fica na auditoria.</span>
          </span>
        </label>
        <div className="mt-5 flex justify-end">
          <Button
            disabled={busy}
            onClick={async () => {
              const { blob, fileName } = await exportPackage(sensitive);
              await platform.saveFile(fileName ?? 'admissao.zip', blob);
              onOpenChange(false);
            }}
          >
            {busy && <Loader2 className="size-4 animate-spin" />} Gerar pacote
          </Button>
        </div>
      </DialogContent>
    </Dialog>
  );
}
