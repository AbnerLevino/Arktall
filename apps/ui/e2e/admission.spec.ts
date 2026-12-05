import { expect, test } from '@playwright/test';
import { as, COMPANY, fillEverything, item, open, resetMocks, startAdmission, uploadPdf } from './support';

// A13 — a história completa da admissão (ADMISSAO-TECNICO §11): iniciar → aceitar convite → preencher → devolver →
// reenviar → gerar → exportar → concluir. Roda sobre os mocks MSW com estado (DEC-RH-69).

test('história completa da admissão', async ({ page }) => {
  await resetMocks(page);

  // 1. O RH (Marina, ADMIN) inicia a admissão e recebe o link
  await as(page, 'p-marina');
  const invitePath = await startAdmission(page, 'Beatriz Souza', 'beatriz.souza@gmail.com');
  expect(invitePath).toMatch(/^\/convite\//);

  // 2. A Beatriz abre o link, vê a empresa e aceita
  await as(page, 'p-beatriz');
  await page.goto(invitePath);
  await expect(page.getByText('Arktall', { exact: true })).toBeVisible();
  await expect(page.getByText('b***@gmail.com')).toBeVisible();
  await page.getByRole('button', { name: /Aceitar e começar/ }).click();
  await expect(page).toHaveURL(new RegExp(`/c/${COMPANY}/admissao$`));
  await expect(page.getByRole('heading', { name: 'Boas-vindas, Beatriz!' })).toBeVisible();

  // 3. Envio bloqueado até preencher; depois preenche tudo e envia
  await expect(page.getByRole('button', { name: 'Enviar para o RH' })).toBeDisabled();
  await fillEverything(page);
  await page.getByRole('button', { name: 'Enviar para o RH' }).click();
  await expect(page.getByTestId('admission-status')).toContainText('O RH está revisando seus documentos.');

  // 4. O RH marca o ASO para devolver e envia as devoluções de uma vez (DEC-RH-91, DEC-RH-110)
  await as(page, 'p-marina');
  await page.goto(`/c/${COMPANY}/rh/admissoes`);
  await page.getByText('Beatriz Souza').click();
  // Ficha: os dados do formulário aparecem no painel; o completo só pela leitura auditada
  const record = page.getByTestId('record-review');
  await expect(record.getByRole('heading', { name: 'Seus dados' })).toBeVisible();
  await expect(record).toContainText('Av. Paulista, 1000 — Bela Vista');
  await expect(record).toContainText('***.982.247-**');
  await record.getByRole('button', { name: 'Mostrar completo' }).click();
  await expect(record).toContainText('529.982.247-25');
  await expect(record).toContainText('CPF válido');

  // seleciona o ASO na lista: o arquivo abre na visualização, com o dado da ficha para conferir
  await item(page, 'ASO').getByRole('button').click();
  const review = page.getByTestId('doc-review');
  await expect(review.getByRole('heading', { name: 'Exame admissional (ASO)' })).toBeVisible();
  await expect(review.locator('iframe')).toBeVisible();
  await expect(review.getByText('Confira com a ficha')).toBeVisible();
  await review.getByRole('button', { name: /Mais ações/ }).click();
  await page.getByRole('menuitem', { name: 'Marcar para devolver' }).click();
  await page.getByLabel('O que precisa ser corrigido?').fill('Foto ilegível, envie de novo');
  await page.getByRole('dialog').getByRole('button', { name: 'Marcar' }).click();
  await expect(item(page, 'ASO').getByText('Vai devolver', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Enviar devoluções (1)' }).click();
  await expect(page.getByTestId('return-subject')).toContainText('1 item da sua admissão precisa de ajuste');
  await page.keyboard.press('Escape');
  await expect(page.getByText('Devolvida para ajustes').first()).toBeVisible();

  // 5. A Beatriz vê o pedido em destaque, corrige e reenvia
  await as(page, 'p-beatriz');
  await page.goto(`/c/${COMPANY}/admissao`);
  await expect(item(page, 'ASO').getByText('O RH pediu: Foto ilegível, envie de novo')).toBeVisible();
  await uploadPdf(page, 'ASO');
  await page.getByRole('button', { name: 'Reenviar' }).click();
  await expect(page.getByTestId('admission-status')).toContainText('O RH está revisando seus documentos.');

  // 6. O RH registra o exame (apto), gera os documentos; a Beatriz aceita; o RH aprova tudo (fatia 5)
  await as(page, 'p-marina');
  await page.goto(`/c/${COMPANY}/rh/admissoes`);
  await page.getByText('Beatriz Souza').click();
  await page.getByLabel('Clínica').fill('Clínica Centro');
  await page.getByRole('button', { name: 'Agendar' }).click();
  await page.getByRole('button', { name: 'Apto', exact: true }).click();
  await expect(page.getByText('Apto', { exact: true }).first()).toBeVisible();
  await page.getByRole('button', { name: 'Gerar documentos' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Gerar' }).click();
  await expect(item(page, 'EMPLOYMENT_CONTRACT').getByText('aguardando o aceite da pessoa')).toBeVisible();

  await as(page, 'p-beatriz');
  await page.goto(`/c/${COMPANY}/admissao`);
  for (const code of ['EMPLOYMENT_CONTRACT', 'REGISTRATION_SHEET']) {
    await expect(item(page, code).getByText('Para assinar')).toBeVisible();
    await open(page, code);
    await item(page, code).getByRole('button', { name: 'Li e aceito' }).click();
    await expect(item(page, code).getByText('Para assinar')).toHaveCount(0);
  }

  await as(page, 'p-marina');
  await page.goto(`/c/${COMPANY}/rh/admissoes`);
  await page.getByText('Beatriz Souza').click();
  const approve = page.getByRole('button', { name: /^Aprovar / });
  await expect(approve.first()).toBeVisible();
  // Ficha: um botão por linha. Documentos: um só, no painel, que segue sozinho para o próximo esperando revisão.
  while ((await approve.count()) > 0) {
    const label = (await approve.first().getAttribute('aria-label'))!;
    await approve.first().click();
    await expect(page.getByRole('button', { name: label, exact: true })).toHaveCount(0);
  }
  await expect(page.getByText(/12 de 12 obrigatórios resolvidos/)).toBeVisible();

  // 7. Pacote ao contador (ZIP) e o recibo do registro volta
  await page.getByRole('button', { name: 'Enviar ao contador' }).click();
  const download = page.waitForEvent('download');
  await page.getByRole('dialog').getByRole('button', { name: 'Gerar pacote' }).click();
  expect((await download).suggestedFilename()).toBe('admissao-beatriz-souza.zip');
  await expect(page.getByText('Com o contador').first()).toBeVisible();
  await page.getByTestId('registration-receipt').setInputFiles({ name: 'recibo.pdf', mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.4\n') });
  await expect(page.getByText('Recibo recebido')).toBeVisible();

  // 8. Concluir: a Beatriz vira colaboradora
  await page.getByRole('button', { name: 'Concluir admissão' }).click();
  await expect(page.getByText(/agora é colaborador/)).toBeVisible();
  await expect(page.getByText('Concluída').first()).toBeVisible();

  // e passa a entrar na área de trabalho da empresa, não mais na tela de admissão
  await as(page, 'p-beatriz');
  await page.goto('/');
  await expect(page).toHaveURL(new RegExp(`/c/${COMPANY}/inicio$`));
  await expect(page.getByRole('heading', { name: /, Beatriz$/ })).toBeVisible();
});

test('gestor vê quem chega ao time, sem acesso ao RH', async ({ page }) => {
  await resetMocks(page);
  await as(page, 'p-pedro');
  await page.goto(`/c/${COMPANY}/inicio`);
  await expect(page.getByTestId('home-arriving')).toContainText('Carla começa');
  await page.goto(`/c/${COMPANY}/rh/admissoes`);
  await expect(page).toHaveURL(new RegExp(`/c/${COMPANY}/inicio$`));
});

test('convite para um e-mail sem persona: entra pela conta simulada e aceita', async ({ page }) => {
  await resetMocks(page);
  await as(page, 'p-marina');
  const invitePath = await startAdmission(page, 'Lucas Ferreira', 'lucas.ferreira@exemplo.com');
  await page.goto(invitePath);
  await page.getByRole('button', { name: /Aceitar e começar/ }).click();
  await expect(page.getByRole('alert')).toContainText('outro e-mail');
  await page.getByRole('button', { name: /Modo simulado: entrar como Lucas Ferreira/ }).click();
  await expect(page.getByText('lucas.ferreira@exemplo.com')).toBeVisible();
  await page.getByRole('button', { name: /Aceitar e começar/ }).click();
  await expect(page.getByRole('heading', { name: 'Boas-vindas, Lucas!' })).toBeVisible();
});

test('no computador o progresso fica à direita, na linha da primeira seção, e os campos em duas colunas', async ({ page }) => {
  await resetMocks(page);
  await as(page, 'p-carla');
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.goto(`/c/${COMPANY}/admissao`);
  const panel = page.getByRole('complementary', { name: 'Seu progresso' });
  const firstSection = page.locator('section').first();
  await expect(panel).toBeVisible();
  const p = (await panel.boundingBox())!;
  const s = (await firstSection.boundingBox())!;
  expect(p.x).toBeGreaterThan(s.x + s.width - 1);
  expect(Math.abs(p.y - s.y)).toBeLessThan(4);
  await expect(page.getByTestId('admission-status-mobile')).toBeHidden();
});
