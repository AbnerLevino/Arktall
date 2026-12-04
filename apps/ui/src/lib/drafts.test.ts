import { beforeEach, describe, expect, it, vi } from 'vitest';
import { clearAllDrafts, purgeLegacyDrafts, readDraft, removeDraft, writeDraft } from './drafts';

// Os testes rodam em Node (sem navegador): um Storage em memória faz o papel do sessionStorage e do localStorage.
class MemoryStorage implements Storage {
  private data = new Map<string, string>();
  get length() {
    return this.data.size;
  }
  clear() {
    this.data.clear();
  }
  getItem(k: string) {
    return this.data.get(k) ?? null;
  }
  key(i: number) {
    return [...this.data.keys()][i] ?? null;
  }
  removeItem(k: string) {
    this.data.delete(k);
  }
  setItem(k: string, v: string) {
    this.data.set(k, String(v));
  }
}

vi.stubGlobal('sessionStorage', new MemoryStorage());
vi.stubGlobal('localStorage', new MemoryStorage());

describe('rascunhos de formulário', () => {
  beforeEach(() => {
    sessionStorage.clear();
    localStorage.clear();
  });

  it('grava na aba (sessionStorage), nunca no localStorage', () => {
    writeDraft('item-1', { cpf: '123' });
    expect(readDraft('item-1')).toEqual({ cpf: '123' });
    expect(sessionStorage.getItem('arktall.draft.item-1')).not.toBeNull();
    expect(localStorage.length).toBe(0);
  });

  it('remove um rascunho', () => {
    writeDraft('item-1', { a: 1 });
    removeDraft('item-1');
    expect(readDraft('item-1')).toBeNull();
  });

  it('ao sair da conta apaga todos os rascunhos e só eles', () => {
    writeDraft('item-1', { a: 1 });
    writeDraft('item-2', { b: 2 });
    sessionStorage.setItem('outra.chave', 'x');
    localStorage.setItem('arktall.draft.antigo', '{}');
    clearAllDrafts();
    expect(readDraft('item-1')).toBeNull();
    expect(readDraft('item-2')).toBeNull();
    expect(sessionStorage.getItem('outra.chave')).toBe('x');
    expect(localStorage.getItem('arktall.draft.antigo')).toBeNull();
  });

  it('apaga rascunhos que versões antigas deixaram no localStorage', () => {
    localStorage.setItem('arktall.draft.item-9', '{"cpf":"123"}');
    localStorage.setItem('arktall.theme', 'dark');
    purgeLegacyDrafts();
    expect(localStorage.getItem('arktall.draft.item-9')).toBeNull();
    expect(localStorage.getItem('arktall.theme')).toBe('dark');
  });
});
