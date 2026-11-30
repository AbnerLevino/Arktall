import { Download, Loader2 } from 'lucide-react';
import { useState } from 'react';
import { useDepartmentManagers, useDepartments, useMembers } from '@/api/queries';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { DialogClose, DialogContent } from '@/components/ui/dialog';
import { cn } from '@/lib/cn';
import { usePlatform } from '@/platform/PlatformProvider';
import { companyName, useCompanyWorkspace } from '@/shell/workspace';
import { datasetLabel, departmentsTable, peopleTable, type DatasetId } from './datasets';
import { exportFileName, exportFormats } from './formats';

/** Modal curto (tamanho `sm`): escolher o que exportar e o formato, e baixar. Só exporta o que o papel já pode ver. */
export function ExportDialog({ onDone }: { onDone: () => void }) {
  const { company, role } = useCompanyWorkspace();
  const platform = usePlatform();
  const canSeePeople = role === 'HR' || role === 'ADMIN';

  const departments = useDepartments(company.companyId);
  const managers = useDepartmentManagers(company.companyId);
  const members = useMembers(company.companyId, canSeePeople);

  const available: DatasetId[] = canSeePeople ? ['people', 'departments'] : ['departments'];
  const [selected, setSelected] = useState<Set<DatasetId>>(() => new Set(available));
  const [formatId, setFormatId] = useState('xlsx');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loading = departments.isPending || managers.isPending || (canSeePeople && members.isPending);
  const format = exportFormats.find((f) => f.id === formatId)!;

  const toggle = (id: DatasetId) =>
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });

  async function run() {
    if (!format.build || !departments.data || !managers.data) return;
    setBusy(true);
    setError(null);
    try {
      const chosen = available.filter((id) => selected.has(id));
      const tables = chosen.map((id) =>
        id === 'people'
          ? peopleTable(members.data ?? [], departments.data)
          : departmentsTable(departments.data, managers.data, canSeePeople ? (members.data ?? []) : null),
      );
      const blob = await format.build(tables);
      const name = exportFileName(
        companyName(company),
        chosen.map((id) => datasetLabel[id]),
        format.extension,
      );
      await platform.saveFile(name, blob);
      onDone();
    } catch {
      setError('Não foi possível gerar o arquivo. Tente de novo.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <DialogContent size="sm" title="Exportar dados" description={`Dados de ${companyName(company)}.`}>
      <fieldset>
        <legend className="mb-2 text-xs font-medium text-muted">O que exportar</legend>
        <div className="flex flex-col gap-1.5">
          {available.map((id) => (
            <label
              key={id}
              className="flex cursor-pointer items-center gap-2.5 rounded-field border border-border px-3 py-2 text-sm hover:bg-select-hover has-[:checked]:border-border-active"
            >
              <input
                type="checkbox"
                checked={selected.has(id)}
                onChange={() => toggle(id)}
                className="size-4 accent-brand"
              />
              {datasetLabel[id]}
            </label>
          ))}
        </div>
      </fieldset>

      <fieldset className="mt-5">
        <legend className="mb-2 text-xs font-medium text-muted">Formato</legend>
        <div className="flex gap-1.5" role="radiogroup">
          {exportFormats.map((f) => {
            const ready = !!f.build;
            return (
              <button
                key={f.id}
                type="button"
                role="radio"
                aria-checked={formatId === f.id}
                disabled={!ready}
                onClick={() => setFormatId(f.id)}
                className={cn(
                  'flex flex-1 flex-col items-center gap-1 rounded-field border px-2 py-2 text-sm outline-none focus-visible:ring-2 focus-visible:ring-brand',
                  formatId === f.id ? 'border-brand bg-brand-soft text-text' : 'border-border text-muted',
                  ready ? 'hover:bg-select-hover' : 'cursor-not-allowed opacity-60',
                )}
              >
                <span className="font-medium">{f.label}</span>
                {ready ? <span className="text-xs text-muted">.{f.extension}</span> : <Badge className="px-1.5 py-0">em breve</Badge>}
              </button>
            );
          })}
        </div>
      </fieldset>

      {error && <p className="mt-4 text-sm text-warning">{error}</p>}

      <div className="mt-6 flex justify-end gap-2">
        <DialogClose asChild>
          <Button variant="ghost">Cancelar</Button>
        </DialogClose>
        <Button onClick={run} disabled={busy || loading || selected.size === 0 || !format.build}>
          {busy || loading ? <Loader2 className="size-4 animate-spin" /> : <Download className="size-4" />}
          Exportar
        </Button>
      </div>
    </DialogContent>
  );
}
