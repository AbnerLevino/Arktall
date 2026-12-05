import { expect, test } from '@playwright/test';
import { as, COMPANY, isoInDays, pick, resetMocks } from './support';

// Fatias 2 e 3 (DEC-RH-100/101): o combo desligado some da nova admissão, e uma turma nasce com um link por pessoa.

test('combo e turma', async ({ page }) => {
  await resetMocks(page);
  await as(page, 'p-marina');

  // Desliga o temporário em RH › Configurações
  await page.goto(`/c/${COMPANY}/rh/configuracoes`);
  await page.getByRole('button', { name: 'Temporário' }).click();
  await page.getByRole('switch', { name: 'Usamos este contrato' }).click();
  await expect(page.getByRole('button', { name: 'Temporário · desligado' })).toBeVisible();

  await page.goto(`/c/${COMPANY}/rh/admissoes/nova`);
  await expect(page.getByRole('button', { name: /^PJ/ })).toBeVisible();
  await expect(page.getByRole('button', { name: /^Temporário/ })).toHaveCount(0);

  await page.getByRole('button', { name: /^CLT\s*Prazo indeterminado/ }).click();
  await page.getByRole('button', { name: 'Continuar' }).click();
  await pick(page, page.getByLabel('Cargo', { exact: true }), 'Dev backend · Desenvolvimento');
  await pick(page, page.getByLabel('Nível'), 'Pleno');
  await page.getByLabel('Salário (R$)').fill('9000');
  await page.getByLabel('Início').fill(isoInDays(20));
  await page.getByRole('button', { name: 'Continuar' }).click();
  await page.getByRole('button', { name: 'Continuar' }).click();

  await page.getByRole('button', { name: 'Admitir várias pessoas (turma)' }).click();
  await page.getByLabel('Nome da turma').fill('Devs de janeiro');
  await page.getByLabel('Pessoa 1', { exact: true }).fill('Ana Costa');
  await page.getByLabel('E-mail').nth(0).fill('ana.costa@example.com');
  await page.getByLabel('Pessoa 2', { exact: true }).fill('Bruno Reis');
  await page.getByLabel('E-mail').nth(1).fill('bruno.reis@example.com');
  await page.getByRole('button', { name: 'Continuar' }).click();

  await page.getByRole('button', { name: 'Iniciar 2 admissões' }).click();
  await expect(page.getByRole('heading', { name: 'Turma Devs de janeiro iniciada: 2 admissões' })).toBeVisible();
  await expect(page.getByTestId('invite-link')).toHaveCount(2);

  await page.goto(`/c/${COMPANY}/rh/admissoes`);
  await expect(page.getByText('Ana Costa')).toBeVisible();
  await expect(page.getByText('Bruno Reis')).toBeVisible();
});
