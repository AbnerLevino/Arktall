import { test } from '@playwright/test';
// Capturas para revisão visual (não é teste de regra). Rodar com SCREENS=1.
test.skip(!process.env.SCREENS, 'só com SCREENS=1');
const as = async (page: import('@playwright/test').Page, personId: string) => {
  await page.goto('/');
  await page.evaluate((p) => { localStorage.clear(); localStorage.setItem('arktall.mock.personId', p); localStorage.setItem('arktall.lastCompanyId', 'company-arktall'); }, personId);
};
test('telas', async ({ page }) => {
  await page.setViewportSize({ width: 1400, height: 900 });
  await as(page, 'p-marina');
  await page.goto('/c/company-arktall/inicio'); await page.waitForTimeout(800);
  await page.screenshot({ path: 'test-results/screens/s-home.png', fullPage: true });
  await page.goto('/c/company-arktall/rh/admissoes'); await page.waitForTimeout(800);
  await page.screenshot({ path: 'test-results/screens/s-list.png', fullPage: true });
  await page.getByText('Carla Mendes').click(); await page.waitForTimeout(800);
  await page.screenshot({ path: 'test-results/screens/s-detail.png', fullPage: true });
  await page.goto('/c/company-arktall/rh/admissoes/nova'); await page.waitForTimeout(500);
  await page.screenshot({ path: 'test-results/screens/s-new.png', fullPage: true });
  await as(page, 'p-carla');
  await page.setViewportSize({ width: 412, height: 915 });
  await page.goto('/'); await page.waitForTimeout(1000);
  await page.screenshot({ path: 'test-results/screens/s-welcome.png', fullPage: true });
});
