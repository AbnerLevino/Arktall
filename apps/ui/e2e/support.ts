import { expect, type Locator, type Page } from '@playwright/test';

// Apoio dos E2E: a "sessão" no modo simulado é a persona guardada no localStorage (sem login até a casca ligar no
// backend). O estado da admissão também mora no localStorage, então trocar de persona não perde nada.

export const COMPANY = 'company-arktall';
export const PDF = Buffer.from('%PDF-1.4\n% arktall e2e\n');

export async function resetMocks(page: Page) {
  await page.goto('/', { waitUntil: 'networkidle' });
  await page.evaluate(() => localStorage.clear());
}

export async function as(page: Page, personId: string) {
  await page.goto('/', { waitUntil: 'networkidle' });
  await page.evaluate(
    ([p, c]) => {
      localStorage.setItem('arktall.mock.personId', p);
      localStorage.setItem('arktall.lastCompanyId', c);
    },
    [personId, COMPANY],
  );
}

/** Escolhe uma opção no seletor do Arktall (Radix Select: a lista abre num portal, fora do campo). */
export async function pick(page: Page, trigger: Locator, option: string | RegExp) {
  await trigger.click();
  await page.getByRole('option', { name: option, exact: typeof option === 'string' }).click();
}

export function isoInDays(days: number) {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
}

/** RH inicia uma admissão CLT pelo assistente e devolve o caminho do link do convite. */
export async function startAdmission(page: Page, name: string, email: string) {
  await page.goto(`/c/${COMPANY}/rh/admissoes/nova`);
  await page.getByRole('button', { name: /^CLT\s*Prazo indeterminado/ }).click();
  await page.getByRole('button', { name: 'Continuar' }).click();
  await page.getByLabel('Ou descreva').fill('Dev Backend');
  await page.getByLabel('Salário (R$)').fill('8500');
  await page.getByLabel('Início').fill(isoInDays(5));
  await page.getByRole('button', { name: 'Continuar' }).click();
  await pick(page, page.getByLabel('Departamento'), 'Plataforma');
  await page.getByRole('button', { name: 'Continuar' }).click();
  await page.getByLabel('Nome da pessoa').fill(name);
  await page.getByLabel('E-mail').fill(email);
  await page.getByRole('button', { name: 'Continuar' }).click();
  await expect(page.getByText('Dev Backend')).toBeVisible();
  await page.getByRole('button', { name: 'Iniciar admissão' }).click();
  const link = (await page.getByTestId('invite-link').textContent())!.trim();
  return new URL(link).pathname;
}

export const item = (page: Page, code: string) => page.getByTestId(`item-${code}`);

/** Abre o item do admitido se estiver fechado. */
export async function open(page: Page, code: string) {
  const header = item(page, code).locator('button[aria-expanded]').first();
  if ((await header.getAttribute('aria-expanded')) === 'false') await header.click();
}

export async function uploadPdf(page: Page, code: string) {
  await open(page, code);
  await item(page, code).getByTestId(`file-${code}`).setInputFiles({ name: `${code.toLowerCase()}.pdf`, mimeType: 'application/pdf', buffer: PDF });
  await item(page, code).getByRole('button', { name: 'Enviar', exact: true }).click();
  await expect(item(page, code).getByText('Enviado', { exact: true })).toBeVisible();
}

/** O admitido preenche todos os obrigatórios de um CLT. */
export async function fillEverything(page: Page) {
  const personal = item(page, 'PERSONAL_DATA');
  await open(page, 'PERSONAL_DATA');
  const fields: Record<string, string> = {
    fullName: 'Beatriz Souza',
    birthDate: '1998-04-12',
    cpf: '529.982.247-25',
    postalCode: '01310-100',
    street: 'Av. Paulista',
    number: '1000',
    district: 'Bela Vista',
    city: 'São Paulo',
    phone: '11999990000',
  };
  for (const [name, value] of Object.entries(fields)) await personal.locator(`[name="${name}"]`).fill(value);
  await pick(page, personal.locator('[data-name="state"]'), 'SP');
  await personal.getByRole('button', { name: 'Salvar' }).click();
  await expect(personal.getByText('Enviado', { exact: true })).toBeVisible();
  // salvou com sucesso: o item fecha sozinho (DEC-RH-74)
  await expect(personal.locator('button[aria-expanded]').first()).toHaveAttribute('aria-expanded', 'false');

  const esocial = item(page, 'ESOCIAL_DIVERSITY');
  await open(page, 'ESOCIAL_DIVERSITY');
  await pick(page, esocial.locator('[data-name="raceColor"]'), 'Parda');
  await esocial.getByRole('radio', { name: 'Não' }).click();
  await esocial.getByRole('button', { name: 'Salvar' }).click();
  await expect(esocial.getByText('Enviado', { exact: true })).toBeVisible();

  await open(page, 'PRIVACY_NOTICE');
  await item(page, 'PRIVACY_NOTICE').getByRole('button', { name: 'Li e estou de acordo' }).click();
  await expect(item(page, 'PRIVACY_NOTICE').getByText('Enviado', { exact: true })).toBeVisible();
  await open(page, 'PRIVACY_NOTICE');
  await expect(item(page, 'PRIVACY_NOTICE').getByText(/Ciência registrada/)).toBeVisible();

  for (const code of ['ID_DOCUMENT', 'PROOF_OF_ADDRESS', 'CIVIL_CERTIFICATE', 'ASO']) await uploadPdf(page, code);

  const benefits = item(page, 'BENEFITS');
  await open(page, 'BENEFITS');
  await benefits.getByRole('radio', { name: 'Quero vale-transporte' }).click();
  await benefits.getByRole('button', { name: 'Salvar' }).click();
  await expect(benefits.getByText('Enviado', { exact: true })).toBeVisible();

  const deps = item(page, 'DEPENDENTS');
  await open(page, 'DEPENDENTS');
  await deps.getByLabel('Não tenho dependentes').check();
  await deps.getByRole('button', { name: 'Salvar' }).click();
  await expect(deps.getByText('Enviado', { exact: true })).toBeVisible();

  const bank = item(page, 'BANK_ACCOUNT');
  await open(page, 'BANK_ACCOUNT');
  await pick(page, bank.locator('[data-name="bankChoice"]'), /^260/);
  await bank.locator('[name="branch"]').fill('0001');
  await bank.locator('[name="accountNumber"]').fill('12345678-9');
  await bank.getByRole('button', { name: 'Salvar' }).click();
  await expect(bank.getByText('Enviado', { exact: true })).toBeVisible();
}
