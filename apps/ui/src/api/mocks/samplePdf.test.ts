import { writeFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { samplePdf } from './admissionStore';

describe('PDF de demonstração', () => {
  it('é um PDF válido: cada entrada da xref aponta para o seu objeto e o startxref para a xref', () => {
    const pdf = samplePdf('Comprovante de residência (teste)', ['Pessoa: Carla Mendes', 'Barra \\ e parênteses ()']);
    const xref = Number(/startxref\n(\d+)/.exec(pdf)![1]);
    expect(pdf.slice(xref).startsWith('xref\n')).toBe(true);
    const offsets = [...pdf.slice(xref).matchAll(/^(\d{10}) 00000 n $/gm)].map((m) => Number(m[1]));
    expect(offsets).toHaveLength(6);
    offsets.forEach((o, i) => expect(pdf.slice(o).startsWith(`${i + 1} 0 obj`)).toBe(true));
    const len = Number(/\/Length (\d+) >>\nstream\n/.exec(pdf)![1]);
    const start = pdf.indexOf('stream\n') + 'stream\n'.length;
    expect(pdf.slice(start + len, start + len + '\nendstream'.length)).toBe('\nendstream');
    if (process.env.PDF_OUT) writeFileSync(process.env.PDF_OUT, Buffer.from(pdf, 'latin1'));
  });
});
