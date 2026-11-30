// Porta "Plataforma" (MVP-1 §3): tudo que é "do computador" passa por aqui. As telas só conhecem esta interface;
// web.ts implementa com APIs do navegador, e o Tauri (apps/desktop) trará a sua implementação.

export interface FileFilter {
  name: string;
  extensions: string[];
}

export interface PickedFile {
  name: string;
  data: Blob;
}

export interface UpdateInfo {
  version: string;
  notes?: string;
}

export interface Platform {
  kind: 'web' | 'tauri' | 'electron';
  secureStore: {
    get(key: string): Promise<string | null>;
    set(key: string, value: string): Promise<void>;
    remove(key: string): Promise<void>;
  };
  notify(title: string, body: string): Promise<void>;
  openFile(filters?: FileFilter[]): Promise<PickedFile | null>;
  saveFile(name: string, data: Blob): Promise<void>;
  openExternal(url: string): Promise<void>;
  checkForUpdate(): Promise<UpdateInfo | null>;
}
