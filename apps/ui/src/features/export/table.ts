// Formato neutro de exportação: os dados viram tabelas simples, e cada formato (Excel, CSV, PDF…) só sabe
// transformar tabelas em arquivo. Assim, um formato novo não precisa conhecer pessoas nem departamentos.

/** Valor de uma célula. Datas civis vêm como `Date` em UTC à meia-noite (ver `civilDate`). */
export type CellValue = string | number | Date | null;

export interface ExportColumn {
  header: string;
  /** Largura sugerida, em caracteres. Formatos sem largura (CSV) ignoram. */
  width?: number;
  kind?: 'text' | 'date';
}

export interface ExportTable {
  /** Nome da aba (Excel) ou da seção (PDF). */
  name: string;
  columns: ExportColumn[];
  rows: CellValue[][];
}

/** `LocalDate` da API ("2026-11-03") → `Date` em UTC, sem deslocar o dia pelo fuso de quem exporta. */
export function civilDate(iso: string | null): Date | null {
  if (!iso) return null;
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(Date.UTC(y, m - 1, d));
}
