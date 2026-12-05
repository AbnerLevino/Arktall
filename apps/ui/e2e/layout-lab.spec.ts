import { expect, test, type Page } from '@playwright/test';
import { as, COMPANY, resetMocks } from './support';

// Laboratório de layouts: os cinco layouts trocam na hora, sem remontar a tela aberta (filtro e formulário ficam),
// a escolha sobrevive ao recarregar e nenhum deixa a página rolar para o lado.

const LAYOUTS = [
  { number: '01', label: 'Barra de apps + abas' },
  { number: '02', label: 'Duas barras, menu recolhível' },
  { number: '03', label: 'Cabeçalho global + menu do app' },
  { number: '04', label: 'Barra de apps + trilha' },
  { number: '05', label: 'Estrutura atual' },
];

/** Troca o layout em Configurações → Aparência. O modal tem que continuar aberto depois da troca (mesmo quando a pílula
 *  das Configurações muda de lugar, no layout 03); fecha no fim para a tela voltar a ser lida. */
async function chooseLayout(page: Page, label: string) {
  const layout = LAYOUTS.find((l) => l.label === label)!;
  const settings = page.getByRole('dialog', { name: 'Configurações' });
  await page.getByRole('button', { name: 'Configurações' }).click();
  await settings.getByRole('button', { name: 'Aparência' }).click();
  const radio = settings.getByRole('radio', { name: `${layout.number} — ${layout.label}` });
  await radio.click();
  await expect(radio).toHaveAttribute('aria-checked', 'true');
  await expect(settings).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(settings).toBeHidden();
}

async function noHorizontalScroll(page: Page) {
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
  expect(overflow).toBeLessThanOrEqual(0);
}

test('troca de layout preserva a tela e persiste', async ({ page }) => {
  await resetMocks(page);
  await as(page, 'p-marina');
  await page.setViewportSize({ width: 1400, height: 900 });

  // Filtro escolhido na lista de Admissões continua escolhido em todos os layouts.
  await page.goto(`/c/${COMPANY}/rh/admissoes`);
  const filter = page.getByRole('tab', { name: 'Em revisão' });
  await filter.click();
  for (const l of LAYOUTS) {
    await chooseLayout(page, l.label);
    await expect(page.getByRole('heading', { name: 'Admissões' })).toBeVisible();
    await expect(filter).toHaveAttribute('aria-selected', 'true');
    await expect(page).toHaveURL(new RegExp(`/c/${COMPANY}/rh/admissoes$`));
    await noHorizontalScroll(page);
  }

  // Formulário preenchido não perde o que foi digitado.
  await page.goto(`/c/${COMPANY}/rh/admissoes/nova`);
  await page.getByRole('button', { name: /^CLT\s*Prazo indeterminado/ }).click();
  await page.getByRole('button', { name: 'Continuar' }).click();
  await page.getByLabel('Ou descreva').fill('Teste de Layout');
  for (const l of LAYOUTS) {
    await chooseLayout(page, l.label);
    await expect(page.getByLabel('Ou descreva')).toHaveValue('Teste de Layout');
  }

  // Persistência: recarregar mantém o layout escolhido.
  await chooseLayout(page, 'Cabeçalho global + menu do app');
  await page.reload();
  await expect(page.getByRole('banner').getByRole('link', { name: 'Início', exact: true })).toBeVisible();
  await expect(page.getByRole('complementary', { name: 'Menu de RH' })).toBeVisible();
});

test('navegação de cada layout leva às páginas do RH', async ({ page }) => {
  await resetMocks(page);
  await as(page, 'p-marina');
  await page.setViewportSize({ width: 1400, height: 900 });
  await page.goto(`/c/${COMPANY}/rh`);

  // 01: abas
  await chooseLayout(page, 'Barra de apps + abas');
  await page.getByRole('navigation', { name: 'Menu de RH' }).getByRole('link', { name: 'Admissões' }).click();
  await expect(page).toHaveURL(new RegExp('/rh/admissoes$'));
  await page.getByText('Carla Mendes').click();
  await expect(page.getByRole('navigation', { name: 'Menu de RH' }).getByRole('link', { name: 'Admissões' })).toHaveAttribute('aria-current', 'page');

  // 04: trilha com o nome da pessoa; o elo da página volta à lista, o do app abre as páginas
  await chooseLayout(page, 'Barra de apps + trilha');
  const trail = page.getByRole('navigation', { name: 'Onde você está' });
  await expect(trail).toContainText('Carla Mendes');
  await trail.getByRole('link', { name: 'Admissões' }).click();
  await expect(page).toHaveURL(new RegExp('/rh/admissoes$'));
  await trail.getByRole('button', { name: 'RH' }).click();
  await page.getByRole('menuitem', { name: 'Visão geral' }).click();
  await expect(page).toHaveURL(new RegExp('/rh$'));

  // 02: menu recolhe e expande, e continua navegável recolhido
  await chooseLayout(page, 'Duas barras, menu recolhível');
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Recolher menu' }).click();
  await page.getByRole('link', { name: 'Admissões', exact: true }).click();
  await expect(page).toHaveURL(new RegExp('/rh/admissoes$'));
  await page.getByRole('button', { name: 'Expandir menu' }).click();

  // 03: cabeçalho global leva ao Início e, pelo menu Aplicações, de volta ao RH
  await chooseLayout(page, 'Cabeçalho global + menu do app');
  await page.keyboard.press('Escape');
  await page.getByRole('banner').getByRole('link', { name: 'Início', exact: true }).click();
  await expect(page).toHaveURL(new RegExp('/inicio$'));
  await page.getByRole('banner').getByRole('button', { name: 'Aplicações' }).click();
  await page.getByRole('menuitem', { name: /^RH/ }).click();
  await expect(page).toHaveURL(new RegExp('/rh$'));
  await page.goBack();
  await expect(page).toHaveURL(new RegExp('/inicio$'));
});

// Capturas para revisão visual (não é teste de regra). Rodar com SCREENS=1.
test('capturas dos cinco layouts', async ({ page }) => {
  test.skip(!process.env.SCREENS, 'só com SCREENS=1');
  await resetMocks(page);
  await as(page, 'p-marina');
  for (const [w, h] of [
    [1400, 900],
    [900, 800],
    [412, 915],
  ]) {
    for (const l of LAYOUTS) {
      for (const name of ['lista', 'detalhe']) {
        // O detalhe abre pela lista (o id da admissão simulada muda a cada recarga), numa largura em que ela cabe.
        await page.setViewportSize({ width: 1400, height: 900 });
        await page.goto(`/c/${COMPANY}/rh/admissoes`);
        if (name === 'detalhe') await page.getByRole('link', { name: /^Carla Mendes/ }).click();
        await page.getByRole('heading', { level: 1 }).waitFor();
        await page.setViewportSize({ width: w, height: h });
        await chooseLayout(page, l.label);
        await page.keyboard.press('Escape');
        await page.mouse.move(w - 1, h / 2);
        await page.waitForTimeout(400);
        await page.screenshot({ path: `test-results/layouts/${w}-${l.number}-${name}.png` });
      }
    }
  }
});
