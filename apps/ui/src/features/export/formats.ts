// Registro de formatos de exportação. Para suportar um formato novo, basta acrescentar um item aqui com
// `build`; o modal de exportar já lista o que estiver no registro.

import type { ExportTable } from './table';

export interface ExportFormat {
  id: string;
  label: string;
  extension: string;
  /** Ausente = formato planejado, aparece como "em breve". */
  build?: (tables: ExportTable[]) => Promise<Blob>;
}

export const exportFormats: ExportFormat[] = [
  {
    id: 'xlsx',
    label: 'Excel',
    extension: 'xlsx',
    async build(tables) {
      // Carregada só ao exportar: a biblioteca não pesa na abertura do app.
      const { default: writeXlsxFile } = await import('write-excel-file/browser');
      return writeXlsxFile(
        tables.map((t) => ({
          sheet: sheetName(t.name),
          stickyRowsCount: 1,
          columns: t.columns.map((c) => ({ width: c.width })),
          data: [
            t.columns.map((c) => ({ value: c.header, fontWeight: 'bold' as const })),
            ...t.rows.map((row) =>
              row.map((value, i) =>
                value === null
                  ? null
                  : value instanceof Date && t.columns[i]?.kind === 'date'
                    ? { value, type: Date, format: 'dd/mm/yyyy' }
                    : { value },
              ),
            ),
          ],
        })),
      ).toBlob();
    },
  },
  { id: 'csv', label: 'CSV', extension: 'csv' },
  { id: 'pdf', label: 'PDF', extension: 'pdf' },
];

/** O Excel limita o nome da aba a 31 caracteres e proíbe alguns símbolos. */
export function sheetName(name: string) {
  return name.replace(/[\\/?*[\]:]/g, ' ').slice(0, 31).trim() || 'Planilha';
}

/** "arktall-pessoas-2026-11-30.xlsx": empresa e conteúdo no nome, sem acento nem espaço. */
export function exportFileName(company: string, what: string[], extension: string, date = new Date()) {
  const slug = (s: string) =>
    s
      .normalize('NFD')
      .replace(/[̀-ͯ]/g, '')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-|-$/g, '');
  const day = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
  return `${[slug(company), ...what.map(slug), day].filter(Boolean).join('-')}.${extension}`;
}
