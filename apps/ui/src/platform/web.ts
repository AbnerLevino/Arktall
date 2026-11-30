import type { FileFilter, PickedFile, Platform } from './platform';

export const webPlatform: Platform = {
  kind: 'web',

  // Na web não existe armazenamento realmente seguro; "lembrar de mim" (DEC-RH-39) usa o persistente do navegador.
  secureStore: {
    async get(key) {
      try {
        return localStorage.getItem(key);
      } catch {
        return null;
      }
    },
    async set(key, value) {
      try {
        localStorage.setItem(key, value);
      } catch {
        // armazenamento bloqueado: a sessão vale só até fechar
      }
    },
    async remove(key) {
      try {
        localStorage.removeItem(key);
      } catch {
        // idem
      }
    },
  },

  async notify(title, body) {
    if (!('Notification' in window)) return;
    if (Notification.permission === 'default') await Notification.requestPermission();
    if (Notification.permission === 'granted') new Notification(title, { body });
  },

  openFile(filters?: FileFilter[]) {
    return new Promise<PickedFile | null>((resolve) => {
      const input = document.createElement('input');
      input.type = 'file';
      if (filters?.length) input.accept = filters.flatMap((f) => f.extensions.map((e) => `.${e}`)).join(',');
      input.onchange = () => {
        const file = input.files?.[0];
        resolve(file ? { name: file.name, data: file } : null);
      };
      input.oncancel = () => resolve(null);
      input.click();
    });
  },

  async saveFile(name, data) {
    const url = URL.createObjectURL(data);
    const a = document.createElement('a');
    a.href = url;
    a.download = name;
    a.click();
    URL.revokeObjectURL(url);
  },

  async openExternal(url) {
    window.open(url, '_blank', 'noopener,noreferrer');
  },

  async checkForUpdate() {
    return null;
  },
};
