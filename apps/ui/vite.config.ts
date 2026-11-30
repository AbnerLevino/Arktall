import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
import { fileURLToPath, URL } from 'node:url';

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
  },
  // O Tauri no Fedora usa WebKitGTK: o build mira o motor mais exigente (MVP-1 §4).
  build: { target: ['es2022', 'safari16'] },
  server: { port: 5173, strictPort: true },
  // Só os testes de unidade; os E2E (e2e/*.spec.ts) rodam no Playwright.
  test: { environment: 'node', include: ['src/**/*.test.ts'] },
});
