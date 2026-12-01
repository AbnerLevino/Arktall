import {
  ArrowLeft,
  Ban,
  Check,
  ChevronDown,
  CircleAlert,
  Eye,
  FilePlus2,
  Link2,
  Loader2,
  PackageCheck,
  RotateCcw,
  UserCheck,
} from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { Link, useParams } from 'react-router';
import { apiGet } from '@/api/client';
import { useDepartments, useMembers } from '@/api/queries';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Dialog, DialogContent } from '@/components/ui/dialog';
import { Field, Input, Textarea } from '@/components/ui/field';
import { cn } from '@/lib/cn';
import { usePlatform } from '@/platform/PlatformProvider';
import { useCompanyWorkspace } from '@/shell/workspace';
import { useAdmission, useAdmissionActions, useAdmissionRecord } from './api';
import { DocumentReview } from './DocumentReview';
import { ItemActions, itemSubtitle, type RowProps } from './ItemActions';
import { Band, JobCard } from './JobProposal';
import { DocumentLink, ItemStatusBadge, ProgressBar, StatusBadge } from './components';
import { dateBR, dateTimeBR, timelineLabel } from './labels';
import { blockingConclusion, canConclude, canExport, canGenerate, isResolved, isTerminal, itemsIn } from './logic';
import type { AdmissionDetail, AdmissionItem, RecordView } from './types';

type Ask = { kind: 'return' | 'waive'; item: AdmissionItem } | { kind: 'cancel' | 'reopen' } | null;

/** RH › Admissões › detalhe (ADMISSAO-TECNICO §5.1, DEC-RH-74): vaga, ficha e documentos em colunas, revisão item a item. */
export function AdmissionDetailPage() {
  const { company } = useCompanyWorkspace();
  const { admissionId = '' } = useParams();
  const admission = useAdmission(company.companyId, admissionId);
  const actions = useAdmissionActions(company.companyId, admissionId);
  const [ask, setAsk] = useState<Ask>(null);
  const [generateOpen, setGenerateOpen] = useState(false);
  const [exportOpen, setExportOpen] = useState(false);
  const [link, setLink] = useState<string | null>(null);
  const departments = useDepartments(company.companyId);
  const members = useMembers(company.companyId, true);

  if (admission.isPending) return <Loader2 className="size-5 animate-spin text-muted" />;
  if (admission.isError) return <p className="text-sm text-muted">{admission.error.message}</p>;
  const a = admission.data;
  const blocking = blockingConclusion(a);
  const dept = departments.data?.find((d) => d.id === a.departmentId)?.name ?? null;
  const manager = members.data?.find((m) => m.membership.id === a.managerMembershipId)?.name ?? null;
  const busy = Object.values(actions).some((m) => m.isPending);
  const lastError = Object.values(actions).find((m) => m.error)?.error?.message;
  const rowProps: RowProps = {
    a,
    companyId: company.companyId,
    busy,
    onApprove: (item) => actions.approve.mutate(item.id),
    onAsk: (kind, item) => setAsk({ kind, item }),
    onRegenerate: (item) => actions.generate.mutate({ itemIds: [item.id] }),
    onUploadSigned: (item, file) => actions.uploadSigned.mutate({ itemId: item.id, file }),
  };

  return (
    <div className="mx-auto max-w-7xl">
      <Link to={`/c/${company.companyId}/rh/admissoes`} className="mb-8 inline-flex items-center gap-1 text-sm text-muted hover:text-text">
        <ArrowLeft className="size-4" /> Admissões
      </Link>

      {/* Nome em cima; ações embaixo, à esquerda, com respiro (pedido do fundador em 2026-12-01). */}
      <header className="mb-6">
        <div className="flex flex-wrap items-center gap-3">
          <h1 className="text-2xl font-semibold tracking-tight">{a.inviteeName}</h1>
          <StatusBadge status={a.status} />
        </div>
        <div className="mt-6 flex flex-wrap gap-2">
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

      <div className="mb-6 max-w-xl">
        <ProgressBar done={a.progress.resolved} total={a.progress.total} tone={a.status === 'CONCLUDED' ? 'ok' : 'brand'} />
        <p className="mt-2 text-xs text-muted">
          {a.progress.resolved} de {a.progress.total} obrigatórios resolvidos
          {a.progress.awaitingReview > 0 && <span className="text-brand-light"> · {a.progress.awaitingReview} esperando sua revisão</span>}
          {!isTerminal(a.status) && blocking.length > 0 && ` · ${blocking.length} ${blocking.length === 1 ? 'falta' : 'faltam'} para enviar ao contador e concluir`}
        </p>
      </div>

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

      {/* DEC-RH-74: card de informação compacto (Vaga) e cards de trabalho espaçosos (Ficha, Documentos), cada um na
          linha inteira; Documentos é independente porque vai ganhar a visualização dos arquivos ao lado da lista. O
          histórico é um rodapé de uma linha que abre a lista completa. */}
      <div className="space-y-6">
        <JobCard a={a} departmentName={dept} managerName={manager} />

        <Group title="Ficha do candidato">
          {a.inviteAccepted && <RecordSummary companyId={company.companyId} admissionId={a.id} />}
          <ItemsList blocks={[{ title: 'Formulários e ciências', items: itemsIn(a, 'RECORD', 'JOB') }]} {...rowProps} />
        </Group>

        <Group title="Documentos">
          <DocumentReview row={rowProps} />
        </Group>

        <History a={a} />

        {!isTerminal(a.status) && (
          <div className="flex justify-center">
            <button onClick={() => setAsk({ kind: 'cancel' })} className="inline-flex items-center gap-1.5 text-sm text-muted hover:text-warning">
              <Ban className="size-4" /> Cancelar admissão
            </button>
          </div>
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

/** Card de trabalho da tela (DEC-RH-74): linha inteira, com os itens que o RH revisa. */
function Group({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section aria-label={title}>
      <Band title={title}>
        <div className="space-y-6">{children}</div>
      </Band>
    </section>
  );
}


/** Blocos de itens dentro de uma faixa; bloco vazio não aparece (ex.: PJ sem ficha de registro). */
function ItemsList({ blocks, ...row }: { blocks: { title: string; items: AdmissionItem[] }[] } & RowProps) {
  const shown = blocks.filter((b) => b.items.length > 0);
  if (shown.length === 0) return null;
  return (
    <div className="space-y-6">
      {shown.map((b) => (
        <div key={b.title}>
          <div className="mb-2 flex items-baseline justify-between">
            <h3 className="text-sm font-semibold">{b.title}</h3>
            <span className="text-xs text-muted">
              {b.items.filter((x) => isResolved(x.status)).length}/{b.items.length} resolvidos
            </span>
          </div>
          <ul className="divide-y divide-border rounded-field border border-border">
            {b.items.map((item) => (
              <ItemRow key={item.id} item={item} row={row} />
            ))}
          </ul>
        </div>
      ))}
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

function ItemRow({ item, row }: { item: AdmissionItem; row: RowProps }) {
  return (
    <li className="px-5 py-3" data-testid={`item-${item.code}`}>
      {/* Nome com largura mínima: se nome + ações não cabem na linha, as ações descem em vez de espremer o nome. */}
      <div className="flex flex-wrap items-center gap-x-6 gap-y-2">
        <div className="min-w-0 flex-1 basis-64">
          <p className="text-sm font-medium">
            {item.label}
            {!item.required && <span className="ml-2 text-xs font-normal text-muted">opcional</span>}
          </p>
          <p className="text-xs text-muted">{itemSubtitle(item)}</p>
        </div>
        <div className="ml-auto flex flex-wrap items-center justify-end gap-1.5">
          <ItemActions item={item} row={row} />
          <span className="ml-2">
            <ItemStatusBadge status={item.status} />
          </span>
        </div>
      </div>
      {item.documents.length > 0 && (
        <div className="mt-1.5 flex flex-wrap gap-1">
          {item.documents.map((d) => (
            <DocumentLink key={d.id} companyId={row.companyId} doc={d} />
          ))}
        </div>
      )}
      {item.status === 'RETURNED' && item.returnComment && (
        <p className="mt-2 rounded-field bg-warning-soft px-2.5 py-1.5 text-xs text-warning">Devolvido: {item.returnComment}</p>
      )}
      {item.status === 'WAIVED' && item.waiveReason && <p className="mt-1 text-xs text-muted">Dispensado: {item.waiveReason}</p>}
    </li>
  );
}

/** Ficha mascarada; dados completos e sensíveis só por leitura auditada (VIEW_SENSITIVE). */
function RecordSummary({ companyId, admissionId }: { companyId: string; admissionId: string }) {
  const record = useAdmissionRecord(companyId, admissionId, true);
  const [full, setFull] = useState<RecordView | null>(null);
  const [open, setOpen] = useState(false);
  const p = record.data?.personal;
  return (
    <div>
      {!p ? (
        <p className="text-sm text-muted">Ficha ainda não preenchida.</p>
      ) : (
        <p className="flex flex-wrap items-center gap-x-6 gap-y-1.5 text-sm">
          <span>{p.fullName}</span>
          <span>
            <span className="text-muted">CPF</span> {p.cpf}
          </span>
          <span>
            <span className="text-muted">Cidade</span> {p.city ? `${p.city}/${p.state}` : '—'}
          </span>
          {record.data?.bankAccount && (
            <span>
              <span className="text-muted">Conta</span> {record.data.bankAccount.bankCode} · {record.data.bankAccount.accountNumber}
            </span>
          )}
        </p>
      )}
      <Dialog open={open} onOpenChange={setOpen}>
        <Button
          size="sm"
          variant="ghost"
          className="mt-1 -ml-2"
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
    </div>
  );
}

/** Histórico como rodapé: o último evento numa linha; "ver tudo" abre a lista completa (auditoria, consulta rara). */
function History({ a }: { a: AdmissionDetail }) {
  if (a.timeline.length === 0) return null;
  const last = a.timeline[a.timeline.length - 1];
  const line = (e: AdmissionDetail['timeline'][number]) => (
    <>
      {timelineLabel[e.action] ?? e.action}
      <span className="text-muted">
        {' · '}
        {dateTimeBR(e.at)}
        {e.actorName && ` · ${e.actorName}`}
      </span>
    </>
  );
  return (
    <details className="group rounded-card border border-border bg-surface px-6 py-3 text-sm shadow-xs">
      <summary className="flex cursor-pointer list-none items-center justify-between gap-3 [&::-webkit-details-marker]:hidden">
        <span className="min-w-0 truncate">
          <span className="mr-2 text-xs font-semibold uppercase tracking-wider text-brand-light">Histórico</span>
          {line(last)}
        </span>
        <span className="flex shrink-0 items-center gap-1 text-xs text-muted">
          ver tudo <ChevronDown className="size-3.5 transition-transform group-open:rotate-180" />
        </span>
      </summary>
      <ol className="mt-3 space-y-2 border-l border-border pl-4">
        {[...a.timeline].reverse().map((e, i) => (
          <li key={i} className="relative">
            <span className="absolute -left-[1.3rem] top-1.5 size-2 rounded-full bg-border-active" />
            {line(e)}
          </li>
        ))}
      </ol>
    </details>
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
