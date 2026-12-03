import { Download } from 'lucide-react';
import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogTrigger } from '@/components/ui/dialog';
import { ExportDialog } from './ExportDialog';

/**
 * "Exportar" no cabeçalho das telas de dados (Pessoas, Departamentos). Exportar é ação da tela, não da navegação: saiu
 * da pílula do topo. O modal só monta enquanto aberto e oferece só o que o papel já pode ver.
 */
export function ExportButton() {
  const [open, setOpen] = useState(false);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="ghost">
          <Download className="size-4" /> Exportar
        </Button>
      </DialogTrigger>
      {open && <ExportDialog onDone={() => setOpen(false)} />}
    </Dialog>
  );
}
