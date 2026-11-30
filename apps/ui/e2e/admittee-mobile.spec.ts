import { expect, test } from '@playwright/test';
import { as, item, open, resetMocks, startAdmission } from './support';

// A12/A13 no celular: o admitido preenche pelo telefone (mobile first, §5.2).

test('admitido no celular: seções, prévia do arquivo e barra de envio', async ({ page }) => {
  await resetMocks(page);
  await as(page, 'p-marina');
  const invitePath = await startAdmission(page, 'Beatriz Souza', 'beatriz.souza@gmail.com');

  await as(page, 'p-beatriz');
  await page.goto(invitePath);
  await page.getByRole('button', { name: /Aceitar e começar/ }).click();
  await expect(page.getByRole('heading', { name: 'Boas-vindas, Beatriz!' })).toBeVisible();

  // no celular aparece "Tirar foto" (câmera) além de escolher arquivo
  await open(page, 'ID_DOCUMENT');
  await expect(item(page, 'ID_DOCUMENT').getByRole('button', { name: 'Tirar foto' })).toBeVisible();
  // prévia antes de enviar; HEIC recusado com explicação
  await item(page, 'ID_DOCUMENT').getByTestId('file-ID_DOCUMENT').setInputFiles({ name: 'rg.heic', mimeType: 'image/heic', buffer: Buffer.from('x') });
  await expect(item(page, 'ID_DOCUMENT').getByText('rg.heic')).toBeVisible();
  await item(page, 'ID_DOCUMENT').getByRole('button', { name: 'Enviar', exact: true }).click();
  await expect(item(page, 'ID_DOCUMENT').getByRole('alert')).toContainText('HEIC');

  // campos obrigatórios marcados e validados antes de enviar ao servidor
  const personal = item(page, 'PERSONAL_DATA');
  await personal.locator('[name="cpf"]').fill('52998224724');
  await expect(personal.locator('[name="cpf"]')).toHaveValue('529.982.247-24');
  await personal.getByRole('button', { name: 'Salvar' }).click();
  await expect(personal.getByText('CPF inválido: confira os números')).toBeVisible();
  await expect(personal.getByText('Obrigatório').first()).toBeVisible();

  // barra de envio fixa, dizendo o que falta
  await expect(page.getByText(/Faltam \d+ itens obrigatórios/).filter({ visible: true })).toBeInViewport();
});
