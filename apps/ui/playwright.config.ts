import { defineConfig, devices } from '@playwright/test';

// E2E (A13) sobre os mocks MSW com estado (DEC-RH-69): a história inteira roda sem backend, até o login existir.
// WebKit: o Playwright não suporta o Fedora oficialmente (a build de Ubuntu pede libicu74/libjpeg-turbo8); ligue com
// E2E_WEBKIT=1 numa máquina com as dependências (CI Ubuntu, macOS).
export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  reporter: [['list']],
  use: {
    baseURL: 'http://localhost:5173',
    trace: 'retain-on-failure',
  },
  webServer: {
    command: 'npm run dev',
    url: 'http://localhost:5173',
    reuseExistingServer: true,
    timeout: 60_000,
  },
  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] }, testIgnore: /admittee-mobile/ },
    { name: 'mobile-chromium', use: { ...devices['Pixel 7'] }, testMatch: /admittee-mobile/ },
    ...(process.env.E2E_WEBKIT ? [{ name: 'webkit', use: { ...devices['Desktop Safari'] } }] : []),
  ],
});
